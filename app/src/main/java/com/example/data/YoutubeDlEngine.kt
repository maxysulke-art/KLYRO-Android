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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.delay

data class ExportResult(
  val uri: Uri,
  val displayName: String,
  val sizeBytes: Long,
  val elapsedMillis: Long,
  val averageSpeedMbPerSecond: Double
)

object YoutubeDlEngine {
  const val CONCURRENT_FRAGMENTS = 4
  @Volatile private var initialized = false

  @Synchronized
  fun initialize(context: Context) {
    if (initialized) return
    val appContext = context.applicationContext
    YoutubeDL.init(appContext)
    FFmpeg.init(appContext)
    initialized = true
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

  /** Extract one English caption track directly with yt-dlp and always timestamp it. */
  suspend fun fetchTranscript(
    context: Context,
    url: String,
    onLog: (String) -> Unit
  ): String {
    val normalizedUrl = YouTubeUrlNormalizer.normalize(url)
    val videoId = extractVideoId(normalizedUrl)
      ?: throw IllegalArgumentException("This YouTube link does not contain a valid video ID.")
    val workDir = File(context.cacheDir, "klyro-captions-${UUID.randomUUID()}")
    if (!workDir.mkdirs()) throw IOException("Could not create a temporary captions folder.")

    val template = File(workDir, "%(title).120B [%(id)s].%(ext)s").absolutePath
    val request = YoutubeDLRequest(normalizedUrl)
      .addOption("--no-playlist")
      .addOption("--skip-download")
      .addOption("--write-subs")
      .addOption("--write-auto-subs")
      .addOption("--sub-langs", "en.*,en")
      .addOption("--sub-format", "vtt/best")
      .addOption("--no-warnings")
      .addOption("-o", template)

    val output = StringBuilder()
    fun record(line: String) {
      if (line.isNotBlank()) {
        output.appendLine(line.trim())
        onLog(line.trim())
      }
    }

    try {
      record("Starting yt-dlp transcript extraction…")
      try {
        val response = executeCaptionStep(request) { _, _, line -> record(line) }
        if (response.out.isNotBlank()) record(response.out)
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Throwable) {
        val details = buildString {
          append(error.message ?: error.javaClass.simpleName)
          if (output.isNotBlank()) append("\n\nyt-dlp output:\n").append(output.toString().trim())
        }
        throw IOException("yt-dlp transcript extraction failed:\n$details", error)
      }

      val captionFile = workDir.walkTopDown()
        .filter { it.isFile && it.extension.lowercase() in setOf("vtt", "srt", "ttml", "srv3") }
        .maxByOrNull { it.lastModified() }
      if (captionFile == null) {
        val details = output.toString().trim()
        throw IOException(
          "yt-dlp completed but did not create an English caption file." +
            if (details.isNotBlank()) "\n\nyt-dlp output:\n$details" else ""
        )
      }

      record("Formatting transcript with timestamps…")
      val transcript = TranscriptFormatter.fromCaptionFile(captionFile)
      if (transcript.isBlank()) {
        throw IOException("The caption file was empty or contained no readable transcript text.")
      }
      return transcript
    } finally {
      runCatching { workDir.deleteRecursively() }
    }
  }

  private suspend fun executeCaptionStep(
    request: YoutubeDLRequest,
    callback: ((Float, Long, String) -> Unit)? = null
  ): com.yausername.youtubedl_android.YoutubeDLResponse {
    val processId = "klyro-transcript-${UUID.randomUUID()}"
    return try {
      withTimeout(40_000L) {
        withContext(Dispatchers.IO) {
          runInterruptible { YoutubeDL.execute(request, processId, true, callback) }
        }
      }
    } catch (timeout: TimeoutCancellationException) {
      YoutubeDL.destroyProcessById(processId)
      throw IOException("Caption extraction timed out after 40 seconds. Check your connection and try again.", timeout)
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
      YoutubeDL.destroyProcessById(processId)
      throw cancelled
    } finally {
      YoutubeDL.destroyProcessById(processId)
    }
  }

  private fun isRateLimit(error: Throwable): Boolean =
    generateSequence(error) { it.cause }.any {
      val message = it.message.orEmpty()
      message.contains("429") || message.contains("Too Many Requests", ignoreCase = true)
    }

  private fun isHttpForbidden(error: Throwable): Boolean =
    generateSequence(error) { it.cause }.any {
      val message = it.message.orEmpty()
      message.contains("403") || message.contains("Forbidden", ignoreCase = true)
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
