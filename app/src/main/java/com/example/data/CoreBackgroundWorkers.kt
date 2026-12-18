package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import android.os.Looper
import android.os.Handler
import android.database.Cursor
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.ProgressHolder
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.example.model.ClipSpec
import com.example.model.DownloadMetrics
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.ffmpeg.FFmpeg
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicLong
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val CHANNEL_ID = "klyro_background_jobs"
private const val NOTIFICATION_ID = 4107
private const val SOURCE_TIMEOUT_MS = 2L * 60L * 60L * 1000L
private const val RENDER_TIMEOUT_MS = 30L * 60L * 1000L
private const val CLIP_EXPORT_FOLDER = "KLYRO_Exports/Smartly clipped"

private fun exactFailure(error: Throwable): String =
  generateSequence(error) { it.cause }.mapNotNull { it.message?.trim()?.takeIf(String::isNotBlank) }
    .distinct().joinToString(" <- ").ifBlank { error.javaClass.name }

private fun failureWithDiagnostics(error: Throwable, recentOutput: List<String>): String =
  buildString {
    append(exactFailure(error))
    if (recentOutput.isNotEmpty()) {
      append("\nRecent yt-dlp output:\n")
      append(recentOutput.takeLast(20).joinToString("\n"))
    }
  }

private suspend fun executeTracked(
  request: YoutubeDLRequest,
  processId: String,
  onProgress: (Float, Long, String) -> Unit
) {
  val processJob = CoroutineScope(currentCoroutineContext()).async(Dispatchers.IO) {
    YoutubeDL.execute(request, processId, true) { progress, eta, line ->
      // A UI/notification/progress callback must never terminate the native yt-dlp process.
      runCatching { onProgress(progress, eta, line) }
    }
  }
  try {
    withTimeout(SOURCE_TIMEOUT_MS) { processJob.await() }
  } catch (timeout: TimeoutCancellationException) {
    runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    processJob.cancelAndJoin()
    throw IOException("yt-dlp timed out after 120 minutes; the process was stopped.", timeout)
  } catch (cancelled: CancellationException) {
    runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    withContext(NonCancellable) { processJob.cancelAndJoin() }
    throw cancelled
  } catch (error: Throwable) {
    runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    throw IOException("yt-dlp failed: ${exactFailure(error)}", error)
  }
}

private fun createJobNotification(context: Context, title: String, message: String, progress: Int): Notification {
  val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  if (Build.VERSION.SDK_INT >= 26) {
    manager.createNotificationChannel(
      NotificationChannel(CHANNEL_ID, "KLYRO background jobs", NotificationManager.IMPORTANCE_LOW)
    )
  }
  return NotificationCompat.Builder(context, CHANNEL_ID)
    .setSmallIcon(android.R.drawable.stat_sys_download)
    .setContentTitle(title)
    .setContentText(message)
    .setOnlyAlertOnce(true)
    .setOngoing(progress in 0..99)
    .setProgress(100, progress.coerceIn(0, 100), false)
    .build()
}

private fun foregroundInfo(context: Context, title: String, message: String, progress: Int): ForegroundInfo {
  val notification = createJobNotification(context, title, message, progress)
  return if (Build.VERSION.SDK_INT >= 29) {
    ForegroundInfo(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
  } else ForegroundInfo(NOTIFICATION_ID, notification)
}

private suspend fun copyCancellable(input: InputStream, output: OutputStream): Long {
  val buffer = ByteArray(64 * 1024)
  var total = 0L
  while (true) {
    currentCoroutineContext().ensureActive()
    val count = input.read(buffer)
    if (count < 0) break
    output.write(buffer, 0, count)
    total += count
  }
  output.flush()
  return total
}

private suspend fun publishOutput(context: Context, file: File, mime: String, relativeFolder: String): String {
  if (!file.isFile || file.length() <= 0L) throw IOException("Export source is missing or empty: ${file.absolutePath}")
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
    val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), relativeFolder)
    if (!folder.exists() && !folder.mkdirs()) throw IOException("Could not create Movies/${relativeFolder}/.")
    val destination = File(folder, file.name)
    try {
      BufferedInputStream(file.inputStream(), 64 * 1024).use { input ->
        BufferedOutputStream(destination.outputStream(), 64 * 1024).use { output ->
          copyCancellable(input, output)
        }
      }
      if (!destination.isFile || destination.length() != file.length() || destination.length() <= 0L)
        throw IOException("Export verification failed: " + destination.absolutePath)
    } catch (error: Throwable) {
      runCatching { destination.delete() }
      throw error
    }
    return destination.absolutePath
  }
  // MediaStore.Files is a generic collection and modern Android restricts its
  // non-media entries to Download/Documents. Use the typed video collection for
  // MP4s in Movies, and Downloads for ZIP archives.
  val isVideo = mime.startsWith("video/")
  val primaryDirectory = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_DOWNLOADS
  val exportFolder = if (isVideo) relativeFolder else relativeFolder
  val collection = if (isVideo) {
    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
  } else {
    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL)
  }
  val values = ContentValues().apply {
    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
    put(MediaStore.MediaColumns.MIME_TYPE, mime)
    put(MediaStore.MediaColumns.RELATIVE_PATH, "$primaryDirectory/$exportFolder/")
    put(MediaStore.MediaColumns.IS_PENDING, 1)
  }
  val resolver = context.contentResolver
  val uri = resolver.insert(collection, values)
    ?: throw IOException("Android could not create ${file.name} in $primaryDirectory/$exportFolder/.")
  try {
    val copied = resolver.openOutputStream(uri, "w")?.use { rawOutput ->
      BufferedOutputStream(rawOutput, 64 * 1024).use { output ->
        BufferedInputStream(file.inputStream(), 64 * 1024).use { input ->
          copyCancellable(input, output)
        }
      }
    } ?: throw IOException("Could not open export destination for " + file.name + ".")
    if (copied != file.length() || copied <= 0L) throw IOException("Export copy verification failed for ${file.name}.")
    if (resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) <= 0)
      throw IOException("Could not finalize export ${file.name}.")
    val size = resolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { cursor: Cursor ->
      if (cursor.moveToFirst()) cursor.getLong(0) else 0L
    } ?: 0L
    if (size <= 0L || size != file.length()) throw IOException("Saved file verification failed for ${file.name}: $size bytes.")
    return "$primaryDirectory/$exportFolder/${file.name}"
  } catch (error: Throwable) {
    runCatching { resolver.delete(uri, null, null) }
    throw error
  }
}

private fun findDownloadedMedia(folder: File): File =
  folder.walkTopDown().firstOrNull { it.isFile && !it.name.endsWith(".part") &&
    it.extension.lowercase() in setOf("mp4", "mkv", "webm", "mov") }
    ?: throw IOException("yt-dlp completed without producing a media file.")

class BulkDownloadWorker(
  context: Context,
  params: WorkerParameters
) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val rawUrl = inputData.getString("url").orEmpty()
    val url = runCatching { YouTubeUrlNormalizer.normalize(rawUrl) }.getOrElse {
      return Result.failure(Data.Builder().putString("error", it.message ?: "Enter a valid YouTube video URL.").build())
    }
    val quality = inputData.getString("quality") ?: "1080p"
    if (quality !in YtDlpFormatSelector.supportedQualities)
      return Result.failure(Data.Builder().putString("error", "Unsupported quality: $quality").build())
    val work = File(applicationContext.cacheDir, "klyro-single-${UUID.randomUUID()}")
    val recentOutput = mutableListOf<String>()
    try {
      setForeground(foregroundInfo(applicationContext, "KLYRO Downloader", "Initializing yt-dlp…", 0))
      setProgress(Data.Builder().putString("stage", "Initializing downloader").putString("current", url).build())
      YoutubeDlEngine.initialize(applicationContext)
      if (!work.mkdirs()) throw IOException("Could not create temporary download folder.")
      val request = YoutubeDLRequest(url).addOption("--no-playlist").addOption("--newline")
        .addOption("--concurrent-fragments", 2)
        .addOption("--retries", 2).addOption("--fragment-retries", 2).addOption("--extractor-retries", 2)
        .addOption("-f", YtDlpFormatSelector.formatSelector(quality))
        .addOption("--merge-output-format", "mp4").addOption("--remux-video", "mp4")
        .also { request -> YtDlpFormatSelector.sortExpression(quality)?.let { request.addOption("-S", it) } }
        .addOption("-o", File(work, "%(title).160B [%(id)s].%(ext)s").absolutePath)
      val processId = "klyro-single-${UUID.randomUUID()}"
      setProgress(Data.Builder().putString("stage", "Downloading video").putString("current", url).putInt("downloadProgress", 0).build())
      val lastProgressAt = AtomicLong(0L)
      val lastNotificationAt = AtomicLong(0L)
      var lastPersistedPercent = -1
      val reportProgress: (Float, Long, String) -> Unit = { progress, eta, line ->
        if (line.isNotBlank()) synchronized(recentOutput) {
          recentOutput += line.trim()
          if (recentOutput.size > 20) recentOutput.removeAt(0)
        }
        val percent = progress.toInt().coerceIn(0, 100)
        val now = android.os.SystemClock.elapsedRealtime()
        if (progress >= 0f && (percent != lastPersistedPercent || now - lastProgressAt.get() >= 1_000L)) {
          lastPersistedPercent = percent
          lastProgressAt.set(now)
          runCatching {
            setProgressAsync(Data.Builder().putString("stage", "Downloading video").putString("current", url)
              .putInt("downloadProgress", percent).putString("downloadLine", line.trim().ifBlank { "Downloading · ETA " + eta + "s" }).build())
          }
        }
        if (progress >= 0f && DownloadWorkerState.shouldPublishUpdate(lastNotificationAt.get(), now, 1_500L)) {
          lastNotificationAt.set(now)
          runCatching {
            (applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
              .notify(NOTIFICATION_ID, createJobNotification(applicationContext, "KLYRO Downloader", quality + " · " + percent + "% · ETA " + eta + "s", percent))
          }
        }
      }
      try {
        executeTracked(request, processId, reportProgress)
      } catch (error: Throwable) {
        if (!YtDlpFormatSelector.isForbiddenError(error) || isStopped) throw error
        // One alternate muxed-format attempt only; discard incomplete fragments first.
        withContext(Dispatchers.IO) {
          work.walkTopDown().filter { it.isFile && (it.name.endsWith(".part") || it.name.endsWith(".ytdl")) }
            .forEach { it.delete() }
        }
        setProgress(Data.Builder().putString("stage", "Retrying with compatible format after HTTP 403")
          .putString("current", url).putInt("downloadProgress", 0).build())
        val fallback = YoutubeDLRequest(url).addOption("--no-playlist").addOption("--newline")
          .addOption("--retries", 1).addOption("--fragment-retries", 1)
          .addOption("-f", YtDlpFormatSelector.fallbackFormatSelector(quality))
          .addOption("--merge-output-format", "mp4").addOption("--remux-video", "mp4")
          .addOption("-o", File(work, "%(title).160B [%(id)s].%(ext)s").absolutePath)
        executeTracked(fallback, processId + "-fallback", reportProgress)
      }
      setProgress(Data.Builder().putString("stage", "Verifying download").putString("current", url).build())
      val output = withContext(Dispatchers.IO) { findDownloadedMedia(work) }
      if (output.length() <= 0L) throw IOException("Downloaded video is empty.")
      val path = withContext(Dispatchers.IO) {
        publishOutput(applicationContext, output, "video/mp4", "KLYRO_Exports")
      }
      val summary = "Download complete · $quality selected; closest available resolution used if exact quality is unavailable."
      setForeground(foregroundInfo(applicationContext, "KLYRO Downloader", summary, 100))
      return Result.success(Data.Builder().putString("summary", summary).putString("savedPath", path)
        .putString("fileName", output.name).putLong("sizeBytes", output.length()).build())
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (error: Throwable) {
      val message = failureWithDiagnostics(error, recentOutput)
      // WorkManager progress persistence is best-effort; a secondary failure must not
      // hide the original native/library/storage exception.
      runCatching {
        setProgress(Data.Builder().putString("stage", "Failed").putString("error", message).build())
      }
      return Result.failure(Data.Builder().putString("error", message).build())
    } finally {
      runCatching { work.deleteRecursively() }
    }
  }
}

class SmartBulkClipWorker(
  context: Context,
  params: WorkerParameters
) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val raw = inputData.getString("clips").orEmpty()
    val keepFiles = inputData.getBoolean("keep_individual", false)
    val clips = runCatching {
      val array = JSONArray(raw)
      (0 until array.length()).map { i ->
        val item = array.getJSONObject(i)
        ClipSpec(item.getString("url"), item.getLong("start"), item.getLong("end"),
          item.getString("mode"), item.getString("label"), true)
      }
    }.getOrElse { return Result.failure(Data.Builder().putString("error", "Invalid clip queue: ${it.message}").build()) }
    if (clips.isEmpty()) return Result.failure(Data.Builder().putString("error", "No clips were selected.").build())
    try { YoutubeDL.init(applicationContext); FFmpeg.init(applicationContext) }
    catch (error: Exception) { return Result.failure(Data.Builder().putString("error", exactFailure(error)).build()) }
    setForeground(foregroundInfo(applicationContext, "KLYRO Smart Bulk Clipper", "Preparing clip batch…", 0))
    val root = File(applicationContext.cacheDir, "klyro-clip-batch-${UUID.randomUUID()}")
    val sources = File(root, "sources")
    val rendered = File(root, "clips")
    if (!sources.mkdirs() || !rendered.mkdirs()) { root.deleteRecursively(); return Result.failure(Data.Builder().putString("error", "Could not create temporary clip batch folders.").build()) }
    val sourceByUrl = mutableMapOf<String, File>()
    val errors = mutableListOf<String>()
    var completed = 0
    try {
      clips.forEachIndexed { index, clip ->
        if (isStopped) return Result.failure(Data.Builder().putString("error", "Clip batch was cancelled.").build())
        val overall = index * 100 / clips.size
        setForeground(foregroundInfo(applicationContext, "KLYRO Smart Bulk Clipper",
          "Rendering ${index + 1}/${clips.size}", overall))
        setProgress(Data.Builder().putString("stage", "Preparing clip").putInt("done", completed).putInt("total", clips.size)
          .putInt("clipIndex", index + 1).putString("clipLabel", clip.label)
          .putString("clipStart", clip.startSeconds.toString()).putString("clipEnd", clip.endSeconds.toString())
          .putString("clipAudio", clip.audioMode).build())
        val recentOutput = mutableListOf<String>()
        try {
          val source = sourceByUrl.getOrPut(clip.url) {
            val folder = File(sources, "source-${sourceByUrl.size}")
            if (!folder.mkdirs()) throw IOException("Could not create source folder.")
            val request = YoutubeDLRequest(clip.url).addOption("--no-playlist")
              .addOption("--newline").addOption("--concurrent-fragments", 4)
              .addOption("-f", "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best")
              .addOption("--merge-output-format", "mp4")
              .addOption("-o", File(folder, "source.%(ext)s").absolutePath)
            setProgress(Data.Builder().putString("stage", "Downloading source video").putInt("done", completed).putInt("total", clips.size).putInt("clipIndex", index + 1).putString("clipLabel", clip.label).putString("clipStart", clip.startSeconds.toString()).putString("clipEnd", clip.endSeconds.toString()).putString("clipAudio", clip.audioMode).putInt("downloadProgress", 0).putString("downloadLine", "Starting source download…").build())
            val processId = "klyro-clip-source-${UUID.randomUUID()}"
            executeTracked(request, processId) { progress, eta, line ->
              if (line.isNotBlank()) { recentOutput += line.trim(); if (recentOutput.size > 20) recentOutput.removeAt(0) }
              setProgressAsync(Data.Builder().putString("stage", "Downloading source video")
                .putInt("done", completed).putInt("total", clips.size).putInt("clipIndex", index + 1)
                .putString("clipLabel", clip.label).putString("clipStart", clip.startSeconds.toString())
                .putString("clipEnd", clip.endSeconds.toString()).putString("clipAudio", clip.audioMode)
                .putInt("downloadProgress", progress.toInt().coerceIn(0, 100))
                .putString("downloadLine", line.trim().ifBlank { "Downloading · ETA ${eta}s" }).build())
            }
            findDownloadedMedia(folder)
          }
          val output = File(rendered, "${(index + 1).toString().padStart(3, '0')}_${safeName(clip.label)}.mp4")
          setProgress(Data.Builder().putString("stage", "Rendering 9:16 video")
            .putInt("done", completed).putInt("total", clips.size).putInt("clipIndex", index + 1)
            .putString("clipLabel", clip.label).putString("clipStart", clip.startSeconds.toString())
            .putString("clipEnd", clip.endSeconds.toString()).putString("clipAudio", clip.audioMode)
            .putInt("renderProgress", 0).putString("errors", errors.joinToString("\n")).build())
          transformClip(applicationContext, source, output, clip) { percent ->
            setProgressAsync(Data.Builder().putString("stage", "Rendering 9:16 video")
              .putInt("done", completed).putInt("total", clips.size).putInt("clipIndex", index + 1)
              .putString("clipLabel", clip.label).putString("clipStart", clip.startSeconds.toString())
              .putString("clipEnd", clip.endSeconds.toString()).putString("clipAudio", clip.audioMode)
              .putInt("renderProgress", percent).build())
          }
          if (!output.exists() || output.length() == 0L) throw IOException("FFmpeg did not create the clip.")
          if (keepFiles) publishOutput(applicationContext, output, "video/mp4", CLIP_EXPORT_FOLDER)
          completed++
        } catch (cancelled: CancellationException) {
          throw cancelled
        } catch (error: Exception) {
          val detail = failureWithDiagnostics(error, recentOutput)
          errors += "${clip.label}: $detail"
          setProgress(Data.Builder().putString("stage", "Clip failed · continuing batch")
            .putInt("done", completed).putInt("total", clips.size).putInt("clipIndex", index + 1)
            .putString("clipLabel", clip.label).putString("error", detail)
            .putString("errors", errors.joinToString("\n")).build())
        }
      }
      if (completed == 0) return Result.failure(Data.Builder()
        .putString("summary", "No clips were rendered.").putString("errors", errors.joinToString("\n")).build())
      setProgress(Data.Builder().putString("stage", "Creating ZIP archive").putInt("done", completed)
        .putInt("total", clips.size).putString("current", "Compressing rendered MP4 files…").build())
      val archive = File(root, "KLYRO_Clips_${System.currentTimeMillis()}.zip")
      ZipOutputStream(FileOutputStream(archive)).use { zip ->
        rendered.listFiles()?.filter { it.isFile && it.extension == "mp4" }?.forEach { file ->
          zip.putNextEntry(ZipEntry(file.name))
          FileInputStream(file).use { it.copyTo(zip) }
          zip.closeEntry()
        }
      }
      if (!archive.isFile || archive.length() <= 0L) throw IOException("ZIP archive is missing or empty.")
      val archivePath = publishOutput(applicationContext, archive, "application/zip", CLIP_EXPORT_FOLDER)
      val summary = "Rendered $completed of ${clips.size} clips. ZIP saved to Download/KLYRO_Exports/Smartly clipped/."
      val result = Data.Builder().putString("summary", summary).putString("archive", archivePath)
        .putString("errors", errors.joinToString("\n")).putInt("completed", completed)
        .putInt("failed", clips.size - completed).build()
      setForeground(foregroundInfo(applicationContext, "KLYRO Smart Bulk Clipper", summary, 100))
      return Result.success(result)
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (error: Exception) {
      val message = exactFailure(error)
      setProgress(Data.Builder().putString("stage", "Failed").putInt("done", completed)
        .putInt("total", clips.size).putString("error", message).build())
      return Result.failure(Data.Builder().putString("summary", "Smart clipping failed.")
        .putString("error", message).putString("errors", errors.joinToString("\n")).build())
    } finally {
      root.deleteRecursively()
    }
  }

  @OptIn(UnstableApi::class)
  private suspend fun transformClip(
    context: Context, source: File, output: File, clip: ClipSpec, onProgress: (Int) -> Unit
  ) {
    try {
      withContext(Dispatchers.Main) {
        withTimeout(RENDER_TIMEOUT_MS) {
          suspendCancellableCoroutine<Unit> { continuation ->
            val mediaItem = MediaItem.Builder().setUri(Uri.fromFile(source))
              .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clip.startSeconds * 1_000L)
                .setEndPositionMs(clip.endSeconds * 1_000L).build()).build()
            val presentation = Presentation.createForWidthAndHeight(
              1080, 1920, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
            val edited = EditedMediaItem.Builder(mediaItem)
              .setEffects(Effects(emptyList(), listOf(presentation)))
              .setRemoveAudio(clip.audioMode == "MUTE").build()
            val transformer = Transformer.Builder(context)
              .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                  if (continuation.isActive) continuation.resume(Unit)
                }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                  if (continuation.isActive) continuation.resumeWithException(
                    IOException("Media3 render failed: ${exactFailure(exportException)}", exportException)
                  )
                }
              }).build()
            val handler = Handler(Looper.getMainLooper())
            val holder = ProgressHolder()
            val poller = object : Runnable {
              override fun run() {
                if (!continuation.isActive) return
                try {
                  if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(0, 100))
                  }
                  handler.postDelayed(this, 1_000L)
                } catch (error: Exception) {
                  if (continuation.isActive) continuation.resumeWithException(error)
                }
              }
            }
            continuation.invokeOnCancellation {
              handler.removeCallbacks(poller)
              runCatching { transformer.cancel() }
            }
            try {
              transformer.start(edited, output.absolutePath)
              handler.post(poller)
            } catch (error: Exception) {
              if (continuation.isActive) continuation.resumeWithException(error)
            }
          }
        }
      }
    } catch (timeout: TimeoutCancellationException) {
      throw IOException("Rendering clip '${clip.label}' timed out after 30 minutes.", timeout)
    }
  }

  private fun safeName(value: String): String = value.replace(Regex("[^A-Za-z0-9_-]"), "_").take(48).ifBlank { "clip" }
}
