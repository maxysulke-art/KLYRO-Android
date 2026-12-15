package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.os.SystemClock
import com.example.model.DownloadMetrics
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.io.IOException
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

  fun initialize(context: Context) {
    YoutubeDL.init(context.applicationContext)
    FFmpeg.init(context.applicationContext)
  }

  fun download720p(
    context: Context,
    url: String,
    onLog: (String) -> Unit
  ): ExportResult = download(context, url, null, null, onLog)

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
      YoutubeDL.execute(
        request,
        UUID.randomUUID().toString(),
        true
      ) { progress, eta, line ->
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

  fun fetchTranscript(
    context: Context,
    url: String,
    onLog: (String) -> Unit
  ): String {
    require(url.startsWith("https://") || url.startsWith("http://")) {
      "Enter a valid video URL."
    }
    val workDir = File(context.cacheDir, "klyro-captions-${UUID.randomUUID()}")
    if (!workDir.mkdirs()) throw IOException("Could not create a temporary captions folder.")
    val template = File(workDir, "%(title).160B [%(id)s].%(ext)s").absolutePath

    fun requestCaptions(auto: Boolean) {
      val request = YoutubeDLRequest(url)
        .addOption("--no-playlist")
        .addOption("--skip-download")
        .addOption("--sub-langs", "all")
        .addOption("--sub-format", "vtt/best")
        .addOption("-o", template)
      if (auto) request.addOption("--write-auto-subs") else request.addOption("--write-subs")
      onLog(if (auto) "Trying auto-generated captions." else "Checking manual captions first.")
      YoutubeDL.execute(request, UUID.randomUUID().toString(), true) { _, _, line ->
        if (line.isNotBlank()) onLog(line.trim())
      }
    }

    try {
      try {
        requestCaptions(auto = false)
      } catch (manualError: Exception) {
        onLog("Manual captions unavailable: ${manualError.message ?: "request failed"}")
      }
      var captionFile = workDir.walkTopDown()
        .filter { it.isFile && it.extension.equals("vtt", ignoreCase = true) }
        .maxByOrNull { it.lastModified() }

      if (captionFile == null) {
        onLog("No manual VTT captions found; falling back to auto-generated captions.")
        workDir.listFiles()?.forEach { it.deleteRecursively() }
        requestCaptions(auto = true)
        captionFile = workDir.walkTopDown()
          .filter { it.isFile && it.extension.equals("vtt", ignoreCase = true) }
          .maxByOrNull { it.lastModified() }
      }

      val file = captionFile ?: throw IOException("No downloadable manual or auto-generated captions were found.")
      return file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
        ?: throw IOException("The captions file was empty.")
    } finally {
      workDir.deleteRecursively()
    }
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
