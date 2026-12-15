package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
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
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val CHANNEL_ID = "klyro_background_jobs"
private const val NOTIFICATION_ID = 4107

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

private fun publishOutput(context: Context, file: File, mime: String, relativeFolder: String): String {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
    val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
      ?: throw IOException("External app storage is unavailable.")
    val folder = File(base, relativeFolder)
    if (!folder.exists() && !folder.mkdirs()) throw IOException("Could not create export folder.")
    val destination = File(folder, file.name)
    file.copyTo(destination, overwrite = true)
    return destination.absolutePath
  }
  val values = ContentValues().apply {
    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
    put(MediaStore.MediaColumns.MIME_TYPE, mime)
    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$relativeFolder/")
    put(MediaStore.MediaColumns.IS_PENDING, 1)
  }
  val collection = MediaStore.Files.getContentUri("external")
  val resolver = context.contentResolver
  val uri = resolver.insert(collection, values) ?: throw IOException("Android could not create ${file.name}.")
  try {
    resolver.openOutputStream(uri, "w")?.use { output -> file.inputStream().use { it.copyTo(output) } }
      ?: throw IOException("Could not open export destination.")
    resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    return uri.toString()
  } catch (error: Exception) {
    resolver.delete(uri, null, null)
    throw error
  }
}

private fun findDownloadedMedia(folder: File): File =
  folder.walkTopDown().firstOrNull { it.isFile && !it.name.endsWith(".part") &&
    it.extension.lowercase() in setOf("mp4", "mkv", "webm", "mov", "mp3", "m4a", "opus") }
    ?: throw IOException("yt-dlp completed without producing a media file.")

class BulkDownloadWorker(
  context: Context,
  params: WorkerParameters
) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val urls = inputData.getString("urls").orEmpty().lines().map(String::trim).filter(String::isNotBlank)
    val quality = inputData.getString("quality") ?: "720p"
    if (urls.isEmpty()) return Result.failure()
    try { YoutubeDL.init(applicationContext); FFmpeg.init(applicationContext) }
    catch (error: Exception) { return Result.failure(Data.Builder().putString("error", error.message).build()) }
    setForeground(foregroundInfo(applicationContext, "KLYRO Bulk Downloader", "Starting queue…", 0))
    var succeeded = 0
    var failed = 0
    val failures = mutableListOf<String>()
    val results = mutableListOf<String>()
    urls.forEachIndexed { index, url ->
      if (isStopped) return Result.failure()
      val percent = (index * 100) / urls.size
      setProgress(Data.Builder().putInt("done", index).putInt("total", urls.size)
        .putString("current", url).putInt("success", succeeded).putInt("failed", failed).build())
      setForeground(foregroundInfo(applicationContext, "KLYRO Bulk Downloader",
        "Item ${index + 1}/${urls.size} · $quality", percent))
      val work = File(applicationContext.cacheDir, "klyro-bulk-${UUID.randomUUID()}")
      try {
        if (!work.mkdirs()) throw IOException("Could not create temporary download folder.")
        val audio = quality == "Audio"
        val format = when (quality) {
          "1080p" -> "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best"
          "Audio" -> "bestaudio/best"
          else -> "bestvideo[height<=720]+bestaudio/best[height<=720]/best"
        }
        val request = YoutubeDLRequest(url).addOption("--no-playlist")
          .addOption("--newline").addOption("--concurrent-fragments", 4)
          .addOption("-f", format).addOption("-o", File(work, "%(title).120B [%(id)s].%(ext)s").absolutePath)
        if (audio) request.addOption("-x").addOption("--audio-format", "mp3")
        else request.addOption("--merge-output-format", "mp4").addOption("--remux-video", "mp4")
        YoutubeDL.execute(request, UUID.randomUUID().toString(), true) { progress, eta, line ->
          if (progress >= 0f) {
            val itemProgress = progress.toInt().coerceIn(0, 100)
            val overall = ((index * 100) + itemProgress) / urls.size
            createJobNotification(applicationContext, "KLYRO Bulk Downloader",
              "Item ${index + 1}/${urls.size} · $itemProgress% · ETA ${eta}s", overall).also {
              (applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(NOTIFICATION_ID, it)
            }
          }
        }
        val output = findDownloadedMedia(work)
        val mime = if (audio) "audio/mpeg" else "video/mp4"
        val saved = publishOutput(applicationContext, output, mime, "KLYRO_Exports")
        succeeded++
        results += "Saved · $url · $saved"
      } catch (error: Exception) {
        failed++
        val failure = "Item ${index + 1} · $url: ${error.message ?: error.javaClass.simpleName}"
        failures += failure
        results += "Failed · $failure"
      } finally {
        work.deleteRecursively()
      }
      setProgress(Data.Builder().putInt("done", index + 1).putInt("total", urls.size)
        .putInt("success", succeeded).putInt("failed", failed)
        .putString("summary", "Completed $succeeded · Failed $failed").build())
    }
    val summary = "Completed $succeeded of ${urls.size}; failed $failed."
    val output = Data.Builder().putString("summary", summary)
      .putString("failures", failures.joinToString("\n")).putString("results", results.joinToString("\n")).build()
    setForeground(foregroundInfo(applicationContext, "KLYRO Bulk Downloader", summary, 100))
    return if (succeeded > 0) Result.success(output) else Result.failure(output)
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
    if (clips.isEmpty()) return Result.failure()
    try { YoutubeDL.init(applicationContext); FFmpeg.init(applicationContext) }
    catch (error: Exception) { return Result.failure(Data.Builder().putString("error", error.message).build()) }
    setForeground(foregroundInfo(applicationContext, "KLYRO Smart Bulk Clipper", "Preparing clip batch…", 0))
    val root = File(applicationContext.cacheDir, "klyro-clip-batch-${UUID.randomUUID()}")
    val sources = File(root, "sources")
    val rendered = File(root, "clips")
    if (!sources.mkdirs() || !rendered.mkdirs()) return Result.failure()
    val sourceByUrl = mutableMapOf<String, File>()
    val errors = mutableListOf<String>()
    var completed = 0
    try {
      clips.forEachIndexed { index, clip ->
        if (isStopped) return Result.failure()
        val overall = index * 100 / clips.size
        setForeground(foregroundInfo(applicationContext, "KLYRO Smart Bulk Clipper",
          "Rendering ${index + 1}/${clips.size}", overall))
        setProgress(Data.Builder().putInt("done", index).putInt("total", clips.size)
          .putString("current", clip.label).build())
        try {
          val source = sourceByUrl.getOrPut(clip.url) {
            val folder = File(sources, "source-${sourceByUrl.size}")
            if (!folder.mkdirs()) throw IOException("Could not create source folder.")
            val request = YoutubeDLRequest(clip.url).addOption("--no-playlist")
              .addOption("--newline").addOption("--concurrent-fragments", 4)
              .addOption("-f", "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best")
              .addOption("--merge-output-format", "mp4")
              .addOption("-o", File(folder, "source.%(ext)s").absolutePath)
            YoutubeDL.execute(request, UUID.randomUUID().toString(), true)
            findDownloadedMedia(folder)
          }
          val output = File(rendered, "${(index + 1).toString().padStart(3, '0')}_${safeName(clip.label)}.mp4")
          transformClip(applicationContext, source, output, clip)
          if (!output.exists() || output.length() == 0L) throw IOException("FFmpeg did not create the clip.")
          if (keepFiles) publishOutput(applicationContext, output, "video/mp4", "KLYRO_Exports")
          completed++
        } catch (error: Exception) {
          errors += "${clip.label}: ${error.message ?: error.javaClass.simpleName}"
        }
      }
      if (completed == 0) return Result.failure(Data.Builder()
        .putString("summary", "No clips were rendered.").putString("errors", errors.joinToString("\n")).build())
      val archive = File(root, "KLYRO_Clips_${System.currentTimeMillis()}.zip")
      ZipOutputStream(FileOutputStream(archive)).use { zip ->
        rendered.listFiles()?.filter { it.isFile && it.extension == "mp4" }?.forEach { file ->
          zip.putNextEntry(ZipEntry(file.name))
          FileInputStream(file).use { it.copyTo(zip) }
          zip.closeEntry()
        }
      }
      val archivePath = publishOutput(applicationContext, archive, "application/zip", "KLYRO_Exports")
      val summary = "Rendered $completed of ${clips.size} clips. ZIP saved to Movies/KLYRO_Exports."
      val result = Data.Builder().putString("summary", summary).putString("archive", archivePath)
        .putString("errors", errors.joinToString("\n")).putInt("completed", completed)
        .putInt("failed", clips.size - completed).build()
      setForeground(foregroundInfo(applicationContext, "KLYRO Smart Bulk Clipper", summary, 100))
      return Result.success(result)
    } finally {
      root.deleteRecursively()
    }
  }

  @OptIn(UnstableApi::class)
  private suspend fun transformClip(context: Context, source: File, output: File, clip: ClipSpec) {
    withContext(Dispatchers.Main) {
      suspendCancellableCoroutine<Unit> { continuation ->
        val mediaItem = MediaItem.Builder()
          .setUri(Uri.fromFile(source))
          .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(clip.startSeconds * 1_000L)
            .setEndPositionMs(clip.endSeconds * 1_000L)
            .build())
          .build()
        val presentation = Presentation.createForWidthAndHeight(
          1080, 1920, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )
        val edited = EditedMediaItem.Builder(mediaItem)
          .setEffects(Effects(emptyList(), listOf(presentation)))
          .setRemoveAudio(clip.audioMode == "MUTE")
          .build()
        lateinit var transformer: Transformer
        transformer = Transformer.Builder(context)
          .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
              if (continuation.isActive) continuation.resume(Unit)
            }
            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
              if (continuation.isActive) continuation.resumeWithException(exportException)
            }
          })
          .build()
        continuation.invokeOnCancellation { transformer.cancel() }
        try {
          transformer.start(edited, output.absolutePath)
        } catch (error: Exception) {
          if (continuation.isActive) continuation.resumeWithException(error)
        }
      }
    }
  }

  private fun safeName(value: String): String = value.replace(Regex("[^A-Za-z0-9_-]"), "_").take(48).ifBlank { "clip" }
}
