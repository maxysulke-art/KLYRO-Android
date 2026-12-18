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

  /**
   * Reads metadata once, chooses exactly one caption track, then makes one paced
   * caption request. A 429 ends this run; we do not immediately fan out to fallbacks.
   */
  suspend fun fetchTranscript(
    context: Context,
    url: String,
    requestedLanguage: String = "auto",
    formatOptions: TranscriptFormatOptions = TranscriptFormatOptions(),
    onLog: (String) -> Unit
  ): String {
    val normalizedUrl = YouTubeUrlNormalizer.normalize(url)
    require(requestedLanguage in setOf("auto", "en", "hi")) { "Choose Original, English, or Hindi." }
    val videoId = extractVideoId(normalizedUrl)
      ?: throw IllegalArgumentException("This YouTube link does not contain a valid video ID.")
    val cache = TranscriptDiskCache(File(context.cacheDir, "klyro-transcript-cache"))
    cache.find(videoId, requestedLanguage)?.let { cached ->
      onLog("Using cached raw captions (${cached.track}); formatting locally…")
      return TranscriptFormatter.fromCaptionFile(cached.rawText, formatOptions)
    }
    onLog("Checking captions…")

    val workDir = File(context.cacheDir, "klyro-captions-${UUID.randomUUID()}")
    if (!workDir.mkdirs()) throw IOException("Could not create a temporary captions folder.")
    try {
      val metadata = try {
        readVideoMetadata(normalizedUrl)
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Throwable) {
        if (isRateLimit(error)) {
          throw IOException(
            "YouTube rate-limited the caption request (HTTP 429). No fallback requests were sent. Wait before trying again.",
            error
          )
        }
        onLog("Video caption metadata unavailable; trying one English auto-caption request.")
        null
      }
      val originalLanguage = metadata?.optString("language")?.takeIf {
        it.isNotBlank() && it != "null"
      }?.substringBefore('-')?.lowercase()
        ?: metadata?.optString("original_language")?.takeIf { it.isNotBlank() && it != "null" }
          ?.substringBefore('-')?.lowercase()

      val manualLanguages = metadata?.optJSONObject("subtitles")?.let { group ->
        group.keys().asSequence().toList()
      }.orEmpty()
      val automaticLanguages = metadata?.optJSONObject("automatic_captions")?.let { group ->
        group.keys().asSequence().toList()
      }.orEmpty()
      val plan = TranscriptRequestPlanner.plan(
        requestedLanguage, originalLanguage, manualLanguages, automaticLanguages
      )
      onLog("Requesting ${if (plan.autoGenerated) "auto-generated" else "manual"} caption track: ${plan.language}.")
      val cachedTrack = cache.read(videoId, plan.language)
      val caption = cachedTrack ?: run {
        onLog("Downloading captions…")
        runYtDlpCaptionRequest(normalizedUrl, workDir, plan, onLog)?.also { raw ->
          if (raw.isNotBlank()) cache.write(videoId, plan.language, raw)
        }
      }
      if (!caption.isNullOrBlank()) {
        onLog("Formatting transcript locally…")
        val formatted = TranscriptFormatter.fromCaptionFile(caption, formatOptions)
        if (formatted.isNotBlank()) return formatted
      }
      throw IOException("No captions were returned for ${plan.language}. YouTube may not provide that track for this video.")
    } finally {
      runCatching { workDir.deleteRecursively() }
    }
  }

  private suspend fun readVideoMetadata(url: String): JSONObject {
    val request = YoutubeDLRequest(url)
      .addOption("--no-playlist")
      .addOption("--skip-download")
      .addOption("--dump-single-json")
      .addOption("--no-warnings")
    var lastFailure: Throwable? = null
    var output: String? = null
    for (attempt in 0..2) {
      try {
        output = executeCaptionStep(request).out
        break
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Throwable) {
        lastFailure = error
        if ((!isRateLimit(error) && !isHttpForbidden(error)) || attempt == 2) throw error
        delay(1_000L * (attempt + 1))
      }
    }
    val response = output ?: throw IOException("Video metadata request did not complete.", lastFailure)
    val jsonStart = response.indexOf('{')
    if (jsonStart < 0) throw IOException("yt-dlp returned no video metadata.")
    return JSONObject(response.substring(jsonStart))
  }

  private suspend fun runYtDlpCaptionRequest(
    url: String,
    workDir: File,
    plan: TranscriptRequestPlanner.Plan,
    onLog: (String) -> Unit
  ): String? {
    val template = File(workDir, "%(title).120B [%(id)s].%(ext)s").absolutePath
    val request = YoutubeDLRequest(url)
      .addOption("--no-playlist")
      .addOption("--skip-download")
      .addOption("--sub-langs", plan.language)
      .addOption("--sub-format", "vtt/best")
      .addOption("--sleep-requests", "1")
      .addOption("--sleep-subtitles", "1")
      .addOption("--retries", "1")
      .addOption("--extractor-retries", "1")
      .addOption("-o", template)
    if (plan.autoGenerated) request.addOption("--write-auto-subs")
    else request.addOption("--write-subs")

    var observedHttpStatus = 0
    var lastFailure: Throwable? = null
    var completed = false
    for (attempt in 0..2) {
      observedHttpStatus = 0
      try {
        executeCaptionStep(request) { _, _, line ->
          if (line.isNotBlank()) {
            Regex("(?i)(?:HTTP\\s+Error\\s+|HTTP/\\d(?:\\.\\d)?\\s+)(403|429)")
              .find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { observedHttpStatus = it }
            onLog(line.trim())
          }
        }
        completed = true
        break
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Throwable) {
        lastFailure = error
        val status = observedHttpStatus.takeIf { it != 0 } ?: when {
          isRateLimit(error) -> 429
          isHttpForbidden(error) -> 403
          else -> 0
        }
        if (status !in setOf(403, 429) || attempt == 2) {
          if (status == 429) throw IOException("YouTube rate-limited the caption request (HTTP 429) after 3 bounded attempts. Wait before trying again.", error)
          if (status == 403) throw IOException("YouTube refused the caption request (HTTP 403) after 3 bounded attempts. Try again later.", error)
          throw IOException("Caption request failed: ${error.message ?: error.javaClass.simpleName}", error)
        }
        val backoff = 1_000L * (attempt + 1)
        onLog("Temporary HTTP $status response; retrying after ${backoff / 1_000}s (attempt ${attempt + 2}/3)…")
        delay(backoff)
      }
    }
    if (!completed && lastFailure != null) throw IOException("Caption request did not complete.", lastFailure)

    val caption = workDir.walkTopDown()
      .filter { it.isFile && it.extension.lowercase() in setOf("vtt", "srt", "ttml", "srv3") }
      .maxByOrNull { it.lastModified() }
    if (caption == null && rateLimited) {
      throw IOException(
        "YouTube rate-limited the caption request (HTTP 429). No fallback requests were sent. Wait before trying again."
      )
    }
    return caption?.readText(Charsets.UTF_8)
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
