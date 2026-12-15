package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import com.example.model.DownloadMetrics
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class ExportResult(
  val uri: Uri,
  val displayName: String,
  val sizeBytes: Long,
  val elapsedMillis: Long,
  val averageSpeedMbPerSecond: Double
)

object YoutubeDlEngine {
  const val CONCURRENT_FRAGMENTS = 4
  private const val CAPTION_RETRY_DELAY_MS = 1_500L

  fun initialize(context: Context) {
    YoutubeDL.init(context.applicationContext)
    FFmpeg.init(context.applicationContext)
  }

  fun download720p(context: Context, url: String, onLog: (String) -> Unit): ExportResult =
    download(context, url, null, null, onLog)

  fun downloadClip(
    context: Context,
    url: String,
    startSeconds: Long,
    endSeconds: Long,
    onLog: (String) -> Unit
  ): ExportResult {
    require(startSeconds >= 0 && endSeconds > startSeconds) {
      "End time must be greater than start time."
    }
    return download(context, url, startSeconds, endSeconds, onLog)
  }

  private fun download(
    context: Context,
    url: String,
    startSeconds: Long?,
    endSeconds: Long?,
    onLog: (String) -> Unit
  ): ExportResult {
    require(url.startsWith("https://") || url.startsWith("http://")) {
      "Enter a valid video URL."
    }
    val workDir = File(context.cacheDir, "klyro-ytdlp-${UUID.randomUUID()}")
    if (!workDir.mkdirs()) throw IOException("Could not create a temporary download folder.")
    val template = File(workDir, "%(title).160B [%(id)s].%(ext)s").absolutePath
    val request = YoutubeDLRequest(url)
      .addOption("--no-playlist")
      .addOption("--newline")
      .addOption("--concurrent-fragments", CONCURRENT_FRAGMENTS)
      .addOption("-f", "bestvideo[height<=720]+bestaudio/best[height<=720]/best")
      .addOption("--merge-output-format", "mp4")
      .addOption("--remux-video", "mp4")
      .addOption("-o", template)

    if (startSeconds != null && endSeconds != null) {
      request
        .addOption("--download-sections", "*${DownloadMetrics.toYtDlpTime(startSeconds)}-${DownloadMetrics.toYtDlpTime(endSeconds)}")
        .addOption("--force-keyframes-at-cuts")
    }

    val startedAt = SystemClock.elapsedRealtime()
    try {
      onLog("Starting yt-dlp; concurrent fragments = $CONCURRENT_FRAGMENTS.")
      YoutubeDL.execute(request, UUID.randomUUID().toString(), true) { progress, eta, line ->
        if (line.isNotBlank()) onLog(line.trim())
        if (progress >= 0f) onLog("Progress: ${progress.toInt()}% · ETA ${eta}s")
      }
      val elapsed = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
      val output = workDir.walkTopDown()
        .filter { it.isFile && !it.name.endsWith(".part") && it.extension.lowercase() in setOf("mp4", "mkv", "webm", "mov") }
        .maxByOrNull { it.lastModified() }
        ?: throw IOException("yt-dlp finished but no completed video file was found.")
      val exportedUri = publishVideo(context, output)
      val size = output.length()
      onLog("Export saved to Movies/KLYRO_Exports.")
      return ExportResult(
        uri = exportedUri,
        displayName = output.name,
        sizeBytes = size,
        elapsedMillis = elapsed,
        averageSpeedMbPerSecond = DownloadMetrics.averageMegabytesPerSecond(size, elapsed)
      )
    } finally {
      workDir.deleteRecursively()
    }
  }

  /**
   * Fetches one explicitly selected language. "auto" means the video's detected original language.
   * Manual subtitles are attempted first, then auto-generated captions. No wildcard language
   * selector is ever sent to yt-dlp.
   */
  fun fetchTranscript(
    context: Context,
    url: String,
    requestedLanguage: String = "auto",
    onLog: (String) -> Unit
  ): String {
    require(url.startsWith("https://") || url.startsWith("http://")) {
      "Enter a valid video URL."
    }
    require(requestedLanguage in setOf("auto", "en", "hi")) { "Choose Original, English, or Hindi." }

    val workDir = File(context.cacheDir, "klyro-captions-${UUID.randomUUID()}")
    if (!workDir.mkdirs()) throw IOException("Could not create a temporary captions folder.")
    val videoId = extractVideoId(url)
    var rateLimited = false
    var networkFailure: Exception? = null

    try {
      val metadata = try {
        readVideoMetadata(url)
      } catch (error: Exception) {
        networkFailure = error
        onLog("Video language metadata unavailable: ${error.message ?: "network error"}")
        null
      }
      val originalLanguage = metadata?.optString("language")?.takeIf {
        it.isNotBlank() && it != "null"
      }?.substringBefore('-')?.lowercase()
        ?: metadata?.optString("original_language")?.takeIf { it.isNotBlank() && it != "null" }?.substringBefore('-')?.lowercase()
      val targetLanguage = when (requestedLanguage) {
        "en", "hi" -> requestedLanguage
        else -> originalLanguage ?: "en"
      }
      val languages = listOf(targetLanguage).distinct()
      onLog("Caption language target: $targetLanguage (${if (requestedLanguage == "auto") "detected original" else "selected"}).")

      for (language in languages) {
        val manual = runYtDlpCaptionRequest(
          url, workDir, language, auto = false, onLog = onLog
        ) { rateLimited = true }
        if (!manual.isNullOrBlank()) return TranscriptFormatter.fromCaptionFile(manual)

        val automatic = runYtDlpCaptionRequest(
          url, workDir, language, auto = true, onLog = onLog
        ) { rateLimited = true }
        if (!automatic.isNullOrBlank()) return TranscriptFormatter.fromCaptionFile(automatic)
      }

      onLog("yt-dlp did not produce a caption file; checking available caption tracks.")
      val fallbackLanguages = listOf(targetLanguage, originalLanguage, "en", "hi")
        .filterNotNull().distinct()
      val trackText = metadata?.let { fetchMetadataCaptionTrack(it, fallbackLanguages, onLog, { error -> networkFailure = error }, { rateLimited = true }) }
      if (!trackText.isNullOrBlank()) return trackText

      if (videoId != null) {
        for (language in fallbackLanguages) {
          try {
            val timedText = fetchTimedText(videoId, language)
            if (!timedText.isNullOrBlank()) {
              val formatted = TranscriptFormatter.fromCaptionFile(timedText)
              if (formatted.isNotBlank()) {
                onLog("Caption track recovered through YouTube timedtext ($language).")
                return formatted
              }
            }
          } catch (error: Exception) {
            if (isRateLimit(error)) rateLimited = true
            networkFailure = error
            onLog("Timedtext lookup for $language failed: ${error.message ?: "network error"}")
          }
        }
      }

      if (rateLimited) {
        throw IOException("YouTube rate-limited the caption request (HTTP 429). No caption track could be recovered. Wait before trying again.")
      }
      if (networkFailure != null) {
        throw IOException("Could not check captions because of a network error: ${networkFailure?.message ?: "connection failed"}. Please retry when the connection is stable.")
      }
      throw IOException("No captions are available for this video in the selected, original, English, or Hindi language.")
    } finally {
      workDir.deleteRecursively()
    }
  }

  private fun readVideoMetadata(url: String): JSONObject {
    val request = YoutubeDLRequest(url)
      .addOption("--no-playlist")
      .addOption("--skip-download")
      .addOption("--dump-single-json")
      .addOption("--no-warnings")
    val output = YoutubeDL.execute(request, UUID.randomUUID().toString(), true).out
    val jsonStart = output.indexOf('{')
    if (jsonStart < 0) throw IOException("yt-dlp returned no video metadata.")
    return JSONObject(output.substring(jsonStart))
  }

  private fun runYtDlpCaptionRequest(
    url: String,
    workDir: File,
    language: String,
    auto: Boolean,
    onLog: (String) -> Unit,
    onRateLimit: () -> Unit
  ): String? {
    repeat(2) { attempt ->
      workDir.listFiles()?.forEach { it.deleteRecursively() }
      val template = File(workDir, "%(title).120B [%(id)s].%(ext)s").absolutePath
      val request = YoutubeDLRequest(url)
        .addOption("--no-playlist")
        .addOption("--skip-download")
        .addOption("--sub-langs", language)
        .addOption("--sub-format", "vtt/best")
        .addOption("-o", template)
        .addOption("--write-subs")
      if (auto) request.addOption("--write-auto-subs")

      onLog(if (auto) "Trying auto-generated $language captions." else "Trying manual $language subtitles.")
      try {
        YoutubeDL.execute(request, UUID.randomUUID().toString(), true) { _, _, line ->
          if (line.isNotBlank()) {
            if (line.contains("429") || line.contains("Too Many Requests", ignoreCase = true)) onRateLimit()
            onLog(line.trim())
          }
        }
      } catch (error: Exception) {
        if (isRateLimit(error)) {
          onRateLimit()
          onLog("HTTP 429 received; ${if (attempt == 0) "waiting briefly before one retry." else "retry also rate-limited."}")
          if (attempt == 0) {
            Thread.sleep(CAPTION_RETRY_DELAY_MS)
            return@repeat
          }
        } else {
          onLog("Caption request failed: ${error.message ?: error.javaClass.simpleName}")
        }
      }
      val caption = workDir.walkTopDown()
        .filter { it.isFile && it.extension.lowercase() in setOf("vtt", "srt", "ttml", "srv3") }
        .maxByOrNull { it.lastModified() }
      if (caption != null) {
        val text = caption.readText(Charsets.UTF_8)
        if (text.isNotBlank()) return text
      }
    }
    return null
  }

  private fun fetchMetadataCaptionTrack(
    metadata: JSONObject,
    languages: List<String>,
    onLog: (String) -> Unit,
    onNetworkFailure: (Exception) -> Unit,
    onRateLimit: () -> Unit
  ): String? {
    val trackGroups = listOf(metadata.optJSONObject("subtitles"), metadata.optJSONObject("automatic_captions"))
    for (language in languages) {
      for (group in trackGroups) {
        val groupObject = group ?: continue
        val trackKey = groupObject.keys().asSequence().firstOrNull { it.equals(language, true) || it.startsWith("$language-", true) } ?: continue
        val tracks = groupObject.optJSONArray(trackKey) ?: continue
        for (index in 0 until tracks.length()) {
          val track = tracks.optJSONObject(index) ?: continue
          val trackUrl = track.optString("url").takeIf { it.startsWith("https://") } ?: continue
          try {
            val content = httpGet(ensureVttFormat(trackUrl))
            if (content.isNotBlank()) {
              onLog("Recovered $language caption track from yt-dlp track metadata.")
              return TranscriptFormatter.fromCaptionFile(content)
            }
          } catch (error: Exception) {
            if (isRateLimit(error)) onRateLimit()
            onNetworkFailure(error)
            onLog("Caption track URL failed: ${error.message ?: "network error"}")
          }
        }
      }
    }
    return null
  }

  private fun fetchTimedText(videoId: String, language: String): String? {
    val encodedId = java.net.URLEncoder.encode(videoId, "UTF-8")
    val encodedLanguage = java.net.URLEncoder.encode(language, "UTF-8")
    val url = "https://www.youtube.com/api/timedtext?v=$encodedId&lang=$encodedLanguage&fmt=vtt"
    return httpGet(url).takeIf { it.isNotBlank() }
  }

  private fun ensureVttFormat(trackUrl: String): String =
    if (trackUrl.contains("fmt=")) trackUrl.replace(Regex("fmt=[^&]+"), "fmt=vtt")
    else trackUrl + if (trackUrl.contains("?")) "&fmt=vtt" else "?fmt=vtt"

  private fun httpGet(url: String): String {
    repeat(2) { attempt ->
      val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 15_000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
      }
      try {
        val code = connection.responseCode
        if (code == 429 && attempt == 0) {
          Thread.sleep(CAPTION_RETRY_DELAY_MS)
          return@repeat
        }
        if (code !in 200..299) throw IOException("HTTP $code")
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      } finally {
        connection.disconnect()
      }
    }
    throw IOException("HTTP 429")
  }

  private fun isRateLimit(error: Throwable): Boolean =
    generateSequence(error) { it.cause }.any {
      val message = it.message.orEmpty()
      message.contains("429") || message.contains("Too Many Requests", ignoreCase = true)
    }

  private fun extractVideoId(url: String): String? {
    val patterns = listOf(
      Regex("[?&]v=([A-Za-z0-9_-]{6,})"),
      Regex("youtu\\.be/([A-Za-z0-9_-]{6,})"),
      Regex("/shorts/([A-Za-z0-9_-]{6,})"),
      Regex("/embed/([A-Za-z0-9_-]{6,})")
    )
    return patterns.firstNotNullOfOrNull { it.find(url)?.groupValues?.getOrNull(1) }
  }

  fun updateEngine(context: Context): Pair<String, String> {
    val before = currentVersion(context)
    val status = YoutubeDL.updateYoutubeDL(context.applicationContext)
    val after = currentVersion(context)
    return before to "$after (${status?.name ?: "unknown status"})"
  }

  private fun currentVersion(context: Context): String {
    val savedName = YoutubeDL.versionName(context)
    val savedTag = YoutubeDL.version(context)
    if (!savedName.isNullOrBlank()) return savedName
    if (!savedTag.isNullOrBlank()) return savedTag
    val versionRequest = YoutubeDLRequest(emptyList()).addOption("--version")
    return YoutubeDL.execute(versionRequest, null, false, null).out.trim().lineSequence().firstOrNull()
      ?.takeIf { it.isNotBlank() } ?: "unknown"
  }

  private fun publishVideo(context: Context, source: File): Uri {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      throw IOException("Movies/KLYRO_Exports publishing requires Android 10 or newer.")
    }
    val safeName = source.name.replace(Regex("[^A-Za-z0-9._() -]"), "_")
    val values = ContentValues().apply {
      put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
      put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
      put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KLYRO_Exports/")
      put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
      ?: throw IOException("Android could not create the export file.")
    try {
      resolver.openOutputStream(uri, "w")?.use { output ->
        source.inputStream().use { input -> input.copyTo(output) }
      } ?: throw IOException("Could not open the export destination.")
      val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
      resolver.update(uri, ready, null, null)
      return uri
    } catch (error: Exception) {
      resolver.delete(uri, null, null)
      throw error
    }
  }
}
