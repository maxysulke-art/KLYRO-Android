package com.example.downloader

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.DownloadFormat
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject

data class DownloadedMedia(val uri: Uri, val fileName: String)

data class VideoFetchResult(
  val videoId: String,
  val title: String,
  val durationSeconds: Int,
  val formats: List<DownloadFormat>,
)

internal fun canonicalizeYouTubeUrl(raw: String): String {
  val uri = runCatching { URI(raw.trim()) }.getOrNull()
    ?: throw IllegalArgumentException("Enter a valid YouTube video or Shorts URL.")
  require(uri.scheme?.lowercase() in setOf("http", "https")) {
    "Enter a valid YouTube video or Shorts URL."
  }
  val host = uri.host?.lowercase()?.removePrefix("www.")
    ?: throw IllegalArgumentException("Enter a valid YouTube video or Shorts URL.")
  val segments = uri.path.orEmpty().split('/').filter(String::isNotBlank)
  fun queryValue(name: String): String? = uri.rawQuery.orEmpty().split('&').firstNotNullOfOrNull { pair ->
    val parts = pair.split('=', limit = 2)
    val key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name())
    if (key == name && parts.size == 2) URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name()) else null
  }
  val videoId = when (host) {
    "youtu.be" -> segments.firstOrNull()
    "youtube.com", "m.youtube.com", "music.youtube.com" -> when (segments.firstOrNull()) {
      "watch" -> queryValue("v")
      "shorts", "embed", "live", "v" -> segments.getOrNull(1)
      else -> null
    }
    else -> null
  }
  require(videoId?.matches(Regex("[A-Za-z0-9_-]{11}")) == true) {
    "Enter a valid YouTube video or Shorts URL."
  }
  return "https://www.youtube.com/watch?v=$videoId"
}

object YoutubeDlEngine {
  private val initializationMutex = Mutex()
  private val operationMutex = Mutex()
  @Volatile private var initialized = false
  private val videoInfoCache = ConcurrentHashMap<String, VideoInfo>()
  private val videoFetchCache = ConcurrentHashMap<String, VideoFetchResult>()

  private fun cacheKey(url: String): String = canonicalizeYouTubeUrl(url).substringAfter("v=")

  private val activeFfmpegProcesses = ConcurrentHashMap<String, Process>()

  private fun addFastExtractionOptions(request: YoutubeDLRequest): YoutubeDLRequest = request
    .addOption("--no-playlist")
    .addOption("--no-warnings")
    .addOption("--no-check-formats")
    .addOption("--ignore-no-formats-error")
    .addOption("--socket-timeout", "8")

  suspend fun initialize(context: Context) = withContext(Dispatchers.IO) {
    initializationMutex.withLock {
      if (!initialized) {
        val appContext = context.applicationContext
        YoutubeDL.getInstance().init(appContext)
        FFmpeg.getInstance().init(appContext)
        initialized = true
      }
    }
  }

  suspend fun updateStable(context: Context) = withContext(Dispatchers.IO) {
    initialize(context)
    operationMutex.withLock {
      YoutubeDL.getInstance().updateYoutubeDL(
        context.applicationContext,
        YoutubeDL.UpdateChannel.STABLE,
      )
    }
  }

  suspend fun getInfo(context: Context, url: String): VideoInfo = withContext(Dispatchers.IO) {
    val canonicalUrl = canonicalizeYouTubeUrl(url)
    val key = cacheKey(canonicalUrl)
    videoInfoCache[key]?.let { return@withContext it }
    initialize(context)
    operationMutex.withLock {
      videoInfoCache[key] ?: run {
        val request = addFastExtractionOptions(YoutubeDLRequest(canonicalUrl))
          .addOption("--skip-download")
        val info = runInterruptible { YoutubeDL.getInstance().getInfo(request) }
        if (videoInfoCache.size >= 32) videoInfoCache.clear()
        videoInfoCache[key] = info
        info
      }
    }
  }

  suspend fun fetchQualities(
    context: Context,
    rawUrl: String,
    clipDurationSeconds: Int? = null,
  ): VideoFetchResult = withContext(Dispatchers.IO) {
    val canonicalUrl = canonicalizeYouTubeUrl(rawUrl)
    val videoId = cacheKey(canonicalUrl)
    videoFetchCache[videoId]?.let { return@withContext it }

    val fastResult = coroutineScope {
      val ios = async(Dispatchers.IO) {
        runCatching { runInterruptible { fetchInnerTubeFormats(videoId, "IOS") } }.getOrNull()
          ?.takeIf { it.formats.isNotEmpty() }
      }
      val androidVr = async(Dispatchers.IO) {
        runCatching { runInterruptible { fetchInnerTubeFormats(videoId, "ANDROID_VR") } }.getOrNull()
          ?.takeIf { it.formats.isNotEmpty() }
      }
      val first = select<Pair<Boolean, VideoFetchResult?>> {
        ios.onAwait { true to it }
        androidVr.onAwait { false to it }
      }
      val winner = first.second ?: if (first.first) androidVr.await() else ios.await()
      ios.cancel()
      androidVr.cancel()
      winner
    }
    if (fastResult != null && fastResult.formats.isNotEmpty()) {
      if (videoFetchCache.size >= 64) videoFetchCache.clear()
      videoFetchCache[videoId] = fastResult
      return@withContext fastResult
    }

    val info = getInfo(context, canonicalUrl)
    val fallback = VideoFetchResult(
      videoId = videoId,
      title = info.title ?: info.fulltitle ?: "YouTube video",
      durationSeconds = info.duration.coerceAtLeast(0),
      formats = formatsFor(info, clipDurationSeconds),
    )
    if (videoFetchCache.size >= 64) videoFetchCache.clear()
    videoFetchCache[videoId] = fallback
    fallback
  }

  private fun fetchInnerTubeFormats(videoId: String, clientName: String): VideoFetchResult? {
    val connection = URL("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
      .openConnection() as HttpURLConnection
    return try {
      connection.requestMethod = "POST"
      connection.connectTimeout = 2500
      connection.readTimeout = 2500
      connection.doOutput = true
      connection.setRequestProperty("Content-Type", "application/json")
      connection.setRequestProperty(
        "User-Agent",
        if (clientName == "IOS") "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"
        else "com.google.android.youtube/19.29.1 (Linux; U; Android 14; en_US; Pixel 8 Pro Build/AP2A.240705.005)",
      )
      val client = JSONObject()
        .put("clientName", clientName)
        .put("clientVersion", if (clientName == "IOS") "19.29.1" else "1.60.19")
        .put("hl", "en").put("gl", "US")
      if (clientName == "IOS") client.put("deviceMake", "Apple").put("deviceModel", "iPhone16,2")
      val requestBody = JSONObject().put("context", JSONObject().put("client", client)).put("videoId", videoId)
      connection.outputStream.use { output ->
        output.write(requestBody.toString().toByteArray(Charsets.UTF_8))
      }
      if (connection.responseCode !in 200..299) return null

      val response = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
      val details = response.optJSONObject("videoDetails") ?: return null
      val duration = details.optString("lengthSeconds").toIntOrNull()?.coerceAtLeast(0) ?: 0
      val streaming = response.optJSONObject("streamingData") ?: return null
      val allFormats = org.json.JSONArray()
      listOf("adaptiveFormats", "formats").forEach { key ->
        streaming.optJSONArray(key)?.let { array ->
          for (index in 0 until array.length()) {
            array.optJSONObject(index)?.let { allFormats.put(it) }
          }
        }
      }

      val available = (0 until allFormats.length()).mapNotNull { allFormats.optJSONObject(it) }
      val audio = available.filter { it.optString("mimeType").startsWith("audio/") }
        .maxByOrNull {
          val mime = it.optString("mimeType")
          (if (mime.startsWith("audio/mp4")) 1_000_000_000L else 0L) + it.optLong("bitrate")
        }
      val audioBytes = audio?.let { streamBytes(it, duration) } ?: 0L
      val videoCandidates = available.filter {
        it.optString("mimeType").startsWith("video/") && it.optInt("height") > 0
      }
      val selectedVideoStreams = listOf(1080, 720, 480, 360).mapNotNull { targetHeight ->
        videoCandidates.filter { it.optInt("height") <= targetHeight }
          .maxWithOrNull(compareBy<JSONObject> { it.optInt("height") }.thenBy { it.optLong("bitrate") })
      }.distinctBy { it.optInt("height") }

      val videoOptions = selectedVideoStreams.map { stream ->
        val height = stream.optInt("height")
        val mimeType = stream.optString("mimeType")
        val videoBytes = streamBytes(stream, duration)
        val codecs = mimeType.substringAfter("codecs=", "").lowercase()
        val hasMuxedAudio = codecs.contains("mp4a")
        val totalBytes = videoBytes + if (hasMuxedAudio) 0L else audioBytes
        val fps = stream.optInt("fps")
        val resolution = when (height) {
          1080 -> "1080p FHD"
          720 -> "720p HD"
          480 -> "480p SD"
          else -> "${height}p"
        }
        DownloadFormat(
          id = stream.optInt("itag").takeIf { it > 0 }?.toString() ?: "inner-$height",
          selector = "bestvideo[height<=$height]+bestaudio/best[height<=$height]/bestvideo+bestaudio/best",
          label = resolution,
          spec = listOfNotNull(
            mimeType.substringBefore(';').substringAfter('/').uppercase(),
            fps.takeIf { it > 0 }?.let { "$it fps" },
          ).joinToString(" • "),
          estimatedSize = sizeLabel(totalBytes),
          bitrateLabel = stream.optLong("bitrate").takeIf { it > 0L }?.let { "${it / 1000L} kbps" } ?: "Bitrate varies",
          isAudioOnly = false,
        )
      }.sortedByDescending { it.heightValue() }

      val audioOption = audio?.let { stream ->
        DownloadFormat(
          id = stream.optInt("itag").takeIf { it > 0 }?.toString() ?: "inner-audio",
          selector = "bestaudio[ext=m4a]/bestaudio/best",
          label = "M4A Audio",
          spec = stream.optString("mimeType").substringBefore(';').substringAfter('/').uppercase(),
          estimatedSize = sizeLabel(audioBytes),
          bitrateLabel = stream.optLong("bitrate").takeIf { it > 0L }?.let { "${it / 1000L} kbps" } ?: "Audio",
          isAudioOnly = true,
        )
      }
      val formats = videoOptions + listOfNotNull(audioOption)
      if (formats.isEmpty()) return null
      VideoFetchResult(
        videoId = videoId,
        title = details.optString("title").ifBlank { "YouTube video" },
        durationSeconds = duration,
        formats = formats,
      )
    } finally {
      connection.disconnect()
    }
  }

  private fun streamBytes(stream: JSONObject, durationSeconds: Int): Long {
    val contentLength = stream.optLong("contentLength").takeIf { it > 0L } ?: 0L
    if (contentLength > 0L) return contentLength
    val bitrate = stream.optLong("bitrate")
    if (bitrate <= 0L || durationSeconds <= 0) return 0L
    return ((bitrate.toDouble() * durationSeconds.toDouble()) / 8.0)
      .coerceAtMost(Long.MAX_VALUE.toDouble()).toLong()
  }

  fun formatsFor(info: VideoInfo, clipDurationSeconds: Int? = null): List<DownloadFormat> {
    val formats = info.formats.orEmpty().filter { !it.formatId.isNullOrBlank() }
    val audio = formats
      .filter { it.vcodec == "none" && it.acodec != "none" && it.ext == "m4a" }
      .maxByOrNull { it.abr.takeIf { rate -> rate > 0 } ?: it.tbr }
    val sourceDuration = info.duration.coerceAtLeast(0)
    val estimateDuration = clipDurationSeconds?.takeIf { it > 0 && sourceDuration > 0 }
      ?: sourceDuration
    val supportedHeights = setOf(1080, 720, 480, 360)

    val videoOptions = formats
      .filter { it.height in supportedHeights && it.vcodec != "none" && it.ext in setOf("mp4", "webm") }
      .groupBy { it.height }
      .mapNotNull { (height, variants) ->
        val chosen = variants.maxWithOrNull(
          compareBy<VideoFormat> { if (it.acodec == "none") 1 else 0 }
            .thenBy { it.tbr }.thenBy { it.fps },
        ) ?: return@mapNotNull null
        val id = chosen.formatId ?: return@mapNotNull null
        val hasAudio = !chosen.acodec.isNullOrBlank() && chosen.acodec != "none"
        val selector = "bestvideo[height<=$height]+bestaudio/best[height<=$height]/bestvideo+bestaudio/best"
        val videoSize = estimatedBytes(chosen, estimateDuration, sourceDuration)
        val audioSize = if (hasAudio) 0L else audio?.let {
          estimatedBytes(it, estimateDuration, sourceDuration)
        } ?: 0L
        val resolution = when (height) {
          1080 -> "1080p FHD"
          720 -> "720p HD"
          480 -> "480p SD"
          else -> "360p"
        }
        DownloadFormat(
          id = id,
          selector = selector,
          label = resolution,
          spec = listOfNotNull(chosen.ext?.uppercase(), chosen.formatNote, chosen.fps.takeIf { it > 0 }?.let { "$it fps" })
            .joinToString(" • ").ifBlank { "Video" },
          estimatedSize = sizeLabel(videoSize + audioSize),
          bitrateLabel = chosen.tbr.takeIf { it > 0 }?.let { "$it kbps" } ?: "Bitrate varies",
          isAudioOnly = false,
        )
      }
      .sortedByDescending { it.heightValue() }

    val audioOption = audio?.let {
      val id = it.formatId ?: return@let null
      val size = estimatedBytes(it, estimateDuration, sourceDuration)
      DownloadFormat(
        id = id,
        selector = "bestaudio[ext=m4a]/bestaudio/best",
        label = "M4A Audio",
        spec = "M4A",
        estimatedSize = sizeLabel(size),
        bitrateLabel = it.abr.takeIf { rate -> rate > 0 }?.let { rate -> "$rate kbps" } ?: "Audio",
        isAudioOnly = true,
      )
    }
    return videoOptions + listOfNotNull(audioOption)
  }

  private fun DownloadFormat.heightValue(): Int =
    Regex("^(\\d+)p").find(label)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

  private fun estimatedBytes(format: VideoFormat, duration: Int, sourceDuration: Int): Long {
    val knownSize = when {
      format.fileSize > 0 -> format.fileSize
      format.fileSizeApproximate > 0 -> format.fileSizeApproximate
      else -> 0L
    }
    val bytes = if (knownSize > 0L) {
      if (duration > 0 && sourceDuration > duration) {
        knownSize.toDouble() * duration.toDouble() / sourceDuration.toDouble()
      } else knownSize.toDouble()
    } else {
      val bitrate = (format.tbr.takeIf { it > 0 } ?: format.abr).toDouble()
      if (bitrate > 0 && duration > 0) bitrate * 1000.0 * duration / 8.0 else 0.0
    }
    return bytes.coerceAtMost(Long.MAX_VALUE.toDouble()).toLong().coerceAtLeast(0L)
  }

  private fun sizeLabel(bytes: Long): String {
    if (bytes <= 0L) return "Size unavailable"
    val mb = bytes / 1_048_576.0
    return if (mb >= 1024.0) "~%.2f GB".format(mb / 1024.0) else "~%.1f MB".format(mb)
  }

  suspend fun download(
    context: Context,
    url: String,
    format: DownloadFormat,
    startTimestamp: String,
    endTimestamp: String,
    processId: String,
    onProgress: (Float, Long, String) -> Unit,
  ): DownloadedMedia = withContext(Dispatchers.IO) {
    initialize(context)
    val canonicalUrl = canonicalizeYouTubeUrl(url)
    operationMutex.withLock {
      val workDir = File(context.cacheDir, "klyro-youtube/$processId")
      if (!workDir.mkdirs() && !workDir.isDirectory) {
        throw IOException("Could not create the temporary download folder.")
      }

      try {
        val hasClipRange = startTimestamp.isNotBlank() && endTimestamp.isNotBlank()
        val downloaded = if (hasClipRange) {
          try {
            executeDownload(canonicalUrl, format, workDir, processId, startTimestamp, endTimestamp, onProgress)
          } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
          } catch (cancelled: YoutubeDL.CanceledException) {
            throw cancelled
          } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw kotlinx.coroutines.CancellationException("Clip download was cancelled.")
          } catch (sectionError: Exception) {
            workDir.listFiles()?.forEach { it.deleteRecursively() }
            onProgress(0f, 0L, "Section clipping failed; downloading the full file for local trimming…")
            val fullFile = executeDownload(canonicalUrl, format, workDir, processId, "", "", onProgress)
            trimWithBundledFfmpeg(
              context = context.applicationContext,
              source = fullFile,
              startTimestamp = startTimestamp,
              endTimestamp = endTimestamp,
              processId = processId,
              audioOnly = format.isAudioOnly,
              onProgress = onProgress,
            )
          }
        } else {
          executeDownload(canonicalUrl, format, workDir, processId, "", "", onProgress)
        }

        val uri = publishOutput(context.applicationContext, downloaded, format.isAudioOnly)
        DownloadedMedia(uri, downloaded.name)
      } finally {
        activeFfmpegProcesses.remove(processId)?.let { process ->
          if (isProcessAlive(process)) process.destroyForcibly()
        }
        workDir.deleteRecursively()
      }
    }
  }

  private fun executeDownload(
    url: String,
    format: DownloadFormat,
    workDir: File,
    processId: String,
    startTimestamp: String,
    endTimestamp: String,
    onProgress: (Float, Long, String) -> Unit,
  ): File {
    val maxHeight = format.heightValue()
    val selector = when {
      format.isAudioOnly -> "bestaudio[ext=m4a]/bestaudio/best"
      maxHeight in setOf(1080, 720, 480, 360) ->
        "bestvideo[height<=$maxHeight]+bestaudio/best[height<=$maxHeight]/bestvideo+bestaudio/best"
      format.selector.isNotBlank() -> format.selector
      else -> throw IOException("Choose a supported video quality before downloading.")
    }
    val request = addFastExtractionOptions(YoutubeDLRequest(url))
      .addOption("--concurrent-fragments", "12")
      .addOption("--buffer-size", "64K")
      .addOption("--http-chunk-size", "10M")
      .addOption("--retries", "3")
      .addOption("--fragment-retries", "3")
      .addOption("--no-mtime")
      .addOption("--newline")
      .addOption("--progress")
      .addOption("-o", File(workDir, "%(title).180B [%(id)s].%(ext)s").absolutePath)
      .addOption("--print", "after_move:filepath")
      .addOption("-f", selector)

    if (format.isAudioOnly) {
      request.addOption("-x")
      request.addOption("--audio-format", "m4a")
      request.addOption("--audio-quality", "0")
    } else {
      request.addOption("--merge-output-format", "mp4")
    }

    if (startTimestamp.isNotBlank() && endTimestamp.isNotBlank()) {
      request.addOption("--download-sections", "*${startTimestamp}-${endTimestamp}")
      request.addOption("--force-keyframes-at-cuts")
    }

    val response = YoutubeDL.getInstance().execute(request, processId, true) { progress, eta, line ->
      onProgress(progress.coerceIn(0f, 100f), eta, line)
    }
    val printedPath = response.out.lineSequence()
      .map { it.trim() }
      .lastOrNull { it.startsWith(workDir.absolutePath) }
    return printedPath?.let(::File)?.takeIf { it.isFile }
      ?: workDir.walkTopDown()
        .filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
        .maxByOrNull { it.lastModified() }
      ?: throw IOException("yt-dlp completed but did not create an output media file.")
  }

  private fun trimWithBundledFfmpeg(
    context: Context,
    source: File,
    startTimestamp: String,
    endTimestamp: String,
    processId: String,
    audioOnly: Boolean,
    onProgress: (Float, Long, String) -> Unit,
  ): File {
    val ffmpeg = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
    if (!ffmpeg.isFile) throw IOException("The bundled FFmpeg executable is missing.")
    val ffmpegLibraries = File(
      context.noBackupFilesDir,
      "youtubedl-android/packages/ffmpeg/usr/lib",
    )
    val extension = if (audioOnly) "m4a" else "mp4"
    val trimmed = File(source.parentFile, "trimmed-${source.nameWithoutExtension}.$extension")
    val command = mutableListOf(
      ffmpeg.absolutePath,
      "-y",
      "-ss", startTimestamp,
      "-to", endTimestamp,
      "-i", source.absolutePath,
    )
    if (audioOnly) command.addAll(listOf("-vn", "-c:a", "copy"))
    else command.addAll(listOf("-c", "copy"))
    command.add(trimmed.absolutePath)

    onProgress(99f, 0L, "Trimming clip locally with FFmpeg…")
    val builder = ProcessBuilder(command).redirectErrorStream(true)
    builder.environment()["LD_LIBRARY_PATH"] =
      ffmpegLibraries.absolutePath + ":" + context.applicationInfo.nativeLibraryDir
    builder.environment()["TMPDIR"] = context.cacheDir.absolutePath
    val process = try {
      builder.start()
    } catch (error: IOException) {
      throw IOException("Could not start the bundled FFmpeg process: ${error.message}", error)
    }
    activeFfmpegProcesses[processId] = process
    try {
      val outputLines = process.inputStream.bufferedReader().use { it.readLines() }
      val exitCode = process.waitFor()
      if (exitCode != 0 || !trimmed.isFile || trimmed.length() == 0L) {
        val diagnostic = outputLines.takeLast(5).joinToString(" ").trim()
        throw IOException(
          diagnostic.takeIf { it.isNotBlank() }
            ?: "FFmpeg could not trim this clip (exit code $exitCode).",
        )
      }
      return trimmed
    } catch (interrupted: InterruptedException) {
      process.destroyForcibly()
      Thread.currentThread().interrupt()
      throw kotlinx.coroutines.CancellationException("Clip trimming was cancelled.")
    } finally {
      activeFfmpegProcesses.remove(processId)
    }
  }

  private fun isProcessAlive(process: Process): Boolean = try {
    process.exitValue()
    false
  } catch (_: IllegalThreadStateException) {
    true
  }

  fun cancel(processId: String): Boolean {
    val downloaderCancelled = runCatching {
      YoutubeDL.getInstance().destroyProcessById(processId)
    }.getOrDefault(false)
    val ffmpegCancelled = activeFfmpegProcesses.remove(processId)?.let { process ->
      if (isProcessAlive(process)) process.destroy()
      true
    } ?: false
    return downloaderCancelled || ffmpegCancelled
  }

  private fun publishOutput(context: Context, source: File, audioOnly: Boolean): Uri {
    val resolver = context.contentResolver
    val mimeType = if (audioOnly) "audio/mp4" else "video/mp4"
    val displayName = source.name
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val collection = if (audioOnly) {
        MediaStore.Downloads.EXTERNAL_CONTENT_URI
      } else {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
      }
      val relativePath = if (audioOnly) {
        "${Environment.DIRECTORY_DOWNLOADS}/KLYRO"
      } else {
        "${Environment.DIRECTORY_MOVIES}/KLYRO"
      }
      val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
      }
      if (!source.isFile || source.length() <= 0L) {
        throw IOException("The downloaded media file is empty or missing.")
      }
      val uri = resolver.insert(collection, values)
        ?: throw IOException("Android could not create the public KLYRO media file.")
      try {
        resolver.openOutputStream(uri, "w")?.use { output ->
          source.inputStream().use { input -> input.copyTo(output) }
        } ?: throw IOException("Could not open the public media file.")
        val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        check(resolver.update(uri, ready, null, null) == 1) {
          "Android could not publish the downloaded media file."
        }
        val publishedSize = resolver.query(
          uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null,
        )?.use { cursor ->
          if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        } ?: 0L
        check(publishedSize > 0L) { "The published media file could not be verified." }
        return uri
      } catch (error: Exception) {
        resolver.delete(uri, null, null)
        throw error
      }
    }

    if (context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      throw IOException("Storage permission is required to save media to the public KLYRO folder on Android 9 and below.")
    }
    val publicFolder = Environment.getExternalStoragePublicDirectory(
      if (audioOnly) Environment.DIRECTORY_DOWNLOADS else Environment.DIRECTORY_MOVIES,
    )
    val folder = File(publicFolder, "KLYRO")
    if (!folder.exists() && !folder.mkdirs()) {
      throw IOException("Could not create the public KLYRO output folder.")
    }
    val destination = File(folder, displayName)
    source.copyTo(destination, overwrite = true)
    check(destination.isFile && destination.length() > 0L) {
      "The downloaded media file could not be verified after saving."
    }
    MediaScannerConnection.scanFile(context, arrayOf(destination.absolutePath), arrayOf(mimeType), null)
    return Uri.fromFile(destination)
  }
}
