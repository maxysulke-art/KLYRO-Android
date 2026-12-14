package com.example.viewmodel

import android.app.Application
import android.content.ContentUris
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import com.example.media.Media3VideoEditorEngine
import com.example.media.VideoEditRequest
import com.example.ui.screens.EditorExportOptions
import java.util.Locale
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsPreferences
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import com.example.downloader.YoutubeDlEngine
import com.example.data.AppearanceDataStore
import com.example.data.AppearancePreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import com.example.model.AspectRatioOption
import com.example.model.ExportStage
import com.example.model.ExportState
import com.example.model.LocalEditorState
import com.example.model.DownloaderState
import com.example.model.RecentProject
import com.example.model.SampleKlyroCatalog
import com.example.model.TaskProgressStatus
import com.example.model.DownloadFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.isActive
import kotlin.coroutines.resume
import java.util.UUID

/**
 * Central state holder for KLYRO Studio.
 * YouTube downloads use yt-dlp/FFmpeg; local edits and exports use Media3 Transformer.
 */
object RecentDownloadsRefresh {
  @Volatile var refresh: (() -> Unit)? = null
  fun request() { refresh?.invoke() }
}

class KlyroViewModel(application: Application) : AndroidViewModel(application) {

  private val appearanceDataStore = AppearanceDataStore(application)
  val appearancePreferences = appearanceDataStore.preferences.stateIn(
    viewModelScope, SharingStarted.Eagerly, AppearancePreferences(),
  )
  private val studioSettings = appearanceDataStore.settings.stateIn(
    viewModelScope, SharingStarted.Eagerly, SettingsPreferences(),
  )

  fun setAppearanceColorMode(colorModeId: String) {
    viewModelScope.launch { appearanceDataStore.setColorMode(colorModeId) }
  }

  private val _recentProjects = MutableStateFlow<List<RecentProject>>(emptyList())
  val recentProjects: StateFlow<List<RecentProject>> = _recentProjects.asStateFlow()

  private val _downloaderState = MutableStateFlow(DownloaderState())
  val downloaderState: StateFlow<DownloaderState> = _downloaderState.asStateFlow()

  private val _editorState = MutableStateFlow(LocalEditorState())
  val editorState: StateFlow<LocalEditorState> = _editorState.asStateFlow()

  private val _exportState = MutableStateFlow(ExportState())
  val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

  private var downloaderJob: Job? = null
  private var previewJob: Job? = null
  private val previewCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, String>>()
  private var playbackJob: Job? = null
  private var exportJob: Job? = null

  private var recentDownloadsObserver: ContentObserver? = null

  init {
    RecentDownloadsRefresh.refresh = { refreshRecentDownloads() }
    recentDownloadsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) { refreshRecentDownloads() }
    }
    getApplication<Application>().contentResolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, recentDownloadsObserver!!)
    refreshRecentDownloads()
  }

  fun refreshRecentDownloads() {
    viewModelScope.launch(Dispatchers.IO) {
      val context = getApplication<Application>()
      val found = mutableListOf<RecentProject>()
      try {
        val resolver = context.contentResolver
        val projection = mutableListOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME,
          MediaStore.Video.Media.DURATION, MediaStore.Video.Media.SIZE, MediaStore.Video.Media.WIDTH,
          MediaStore.Video.Media.HEIGHT, MediaStore.Video.Media.DATE_ADDED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) projection.add(MediaStore.Video.Media.RELATIVE_PATH)
        else projection.add(MediaStore.Video.Media.DATA)
        val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val selection = if (modern) "${MediaStore.Video.Media.RELATIVE_PATH} = ?" else "${MediaStore.Video.Media.DATA} LIKE ?"
        val args = arrayOf(if (modern) "Movies/KLYRO/" else "%/Movies/KLYRO/%")
        resolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, projection.toTypedArray(), selection, args,
          "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
          val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
          val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
          val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
          val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
          val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
          val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
          while (cursor.moveToNext()) {
            val mediaUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idCol))
            val duration = (cursor.getLong(durationCol) / 1000L).toInt().coerceAtLeast(0)
            val width = cursor.getInt(widthCol); val height = cursor.getInt(heightCol)
            val ratio = when { width == 0 || height == 0 -> AspectRatioOption.ORIGINAL; width == height -> AspectRatioOption.SQUARE_1_1; width > height -> AspectRatioOption.LANDSCAPE_16_9; else -> AspectRatioOption.PORTRAIT_9_16 }
            val bytes = cursor.getLong(sizeCol)
            val date = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(cursor.getLong(dateCol) * 1000L))
            found.add(RecentProject(mediaUri.toString(), cursor.getString(nameCol) ?: "Video", "Movies/KLYRO", duration,
              if (width > 0 && height > 0) "${width}×${height}" else "Video", ratio, date, 0,
              if (bytes >= 0L) String.format(Locale.US, "%.1f MB", bytes / 1048576.0) else "Size unavailable"))
          }
        }
      } catch (_: SecurityException) {
        _recentProjects.value = emptyList()
        return@launch
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (_: Exception) { }
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && found.isEmpty()) {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "KLYRO")
        folder.listFiles()?.filter { it.isFile && it.extension.lowercase() in setOf("mp4", "mkv", "webm", "mov", "m4v", "3gp") }
          ?.sortedByDescending { it.lastModified() }?.forEach { file ->
            val mime = when (file.extension.lowercase()) {
              "mkv" -> "video/x-matroska"
              "webm" -> "video/webm"
              "mov" -> "video/quicktime"
              "3gp" -> "video/3gpp"
              else -> "video/mp4"
            }
            val mediaUri = suspendCancellableCoroutine<Uri?> { continuation ->
              MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime)) { _, scannedUri ->
                if (continuation.isActive) continuation.resume(scannedUri)
              }
            } ?: return@forEach
            val retriever = MediaMetadataRetriever()
            val metadata = try {
              retriever.setDataSource(context, mediaUri)
              val duration = ((retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000L).toInt()
              val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
              val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
              Triple(duration, width, height)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
              throw cancelled
            } catch (_: Exception) {
              Triple(0, 0, 0)
            } finally {
              retriever.release()
            }
            val ratio = when {
              metadata.second == 0 || metadata.third == 0 -> AspectRatioOption.ORIGINAL
              metadata.second == metadata.third -> AspectRatioOption.SQUARE_1_1
              metadata.second > metadata.third -> AspectRatioOption.LANDSCAPE_16_9
              else -> AspectRatioOption.PORTRAIT_9_16
            }
            found.add(RecentProject(
              mediaUri.toString(), file.name, "Movies/KLYRO", metadata.first,
              if (metadata.second > 0 && metadata.third > 0) "${metadata.second}×${metadata.third}" else "Video",
              ratio, SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(file.lastModified())), 0,
              String.format(Locale.US, "%.1f MB", file.length() / 1048576.0),
            ))
          }
      }
      _recentProjects.value = found.distinctBy { it.id }
    }
  }

  override fun onCleared() {
    activeDownloaderProcessId?.let(YoutubeDlEngine::cancel)
    activeDownloaderProcessId = null
    recentDownloadsObserver?.let { getApplication<Application>().contentResolver.unregisterContentObserver(it) }
    RecentDownloadsRefresh.refresh = null
    super.onCleared()
  }
  @OptIn(UnstableApi::class)
  private val videoEditorEngine by lazy { Media3VideoEditorEngine(getApplication<Application>()) }

  private fun extractYouTubeId(url: String): String? {
    return Regex("""(?:[?&]v=|youtu\.be/|youtube\.com/(?:shorts/|live/|embed/))([A-Za-z0-9_-]{11})(?:[?&#/]|$)""")
      .find(url)?.groupValues?.getOrNull(1)
  }

  // --- YouTube Downloader ---

  fun updateDownloaderUrl(url: String) {
    val current = _downloaderState.value
    if (current.status == TaskProgressStatus.RUNNING) return
    val videoId = extractYouTubeId(url)
    if (videoId != null && current.videoId == videoId) {
      _downloaderState.update { it.copy(urlInput = url) }
      return
    }
    downloaderJob?.cancel()
    previewJob?.cancel()
    _downloaderState.update {
      it.copy(
        urlInput = url,
        videoId = videoId,
        thumbnailUrl = videoId?.let { id -> "https://i.ytimg.com/vi/$id/hqdefault.jpg" },
        previewChannel = "",
        formats = emptyList(),
        selectedFormat = null,
        title = "",
        durationSeconds = 0,
        durationLabel = "",
        isLoadingInfo = false,
        status = TaskProgressStatus.IDLE,
        progress = 0f,
        downloadedUri = null,
        downloadedFileName = null,
        errorMessage = null,
        statusMessage = "Ready to download. Fetch formats only when you need a quality choice.",
      )
    }
    if (videoId != null) {
      val cached = previewCache[videoId]
      if (cached != null) {
        _downloaderState.update { it.copy(title = cached.first, previewChannel = cached.second) }
      } else {
        previewJob = viewModelScope.launch(Dispatchers.IO) {
          val preview = try {
            fetchOEmbed(url)
          } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
          } catch (_: Exception) {
            null
          } ?: return@launch
          previewCache[videoId] = preview
          _downloaderState.update { current ->
            if (current.videoId == videoId) current.copy(title = preview.first, previewChannel = preview.second) else current
          }
        }
      }
    }
  }

  private fun fetchOEmbed(url: String): Pair<String, String>? {
    val endpoint = URL("https://www.youtube.com/oembed?url=${Uri.encode(url)}&format=json")
    val connection = endpoint.openConnection() as HttpURLConnection
    return try {
      connection.connectTimeout = 180
      connection.readTimeout = 180
      connection.requestMethod = "GET"
      connection.setRequestProperty("Accept", "application/json")
      val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
      val title = json.optString("title").trim()
      val channel = json.optString("author_name").trim()
      if (title.isBlank()) null else title to channel
    } finally {
      connection.disconnect()
    }
  }

  fun updateDownloaderStart(timestamp: String) {
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    _downloaderState.update { it.copy(startTimestamp = timestamp, errorMessage = null) }
  }

  fun updateDownloaderEnd(timestamp: String) {
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    _downloaderState.update { it.copy(endTimestamp = timestamp, errorMessage = null) }
  }

  fun selectDownloaderFormat(format: DownloadFormat) {
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    _downloaderState.update { it.copy(selectedFormat = format) }
    viewModelScope.launch { appearanceDataStore.setStringSetting("last_quality", format.label) }
  }

  private fun isValidYouTubeUrl(raw: String): Boolean {
    val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
    if (uri.scheme !in setOf("http", "https")) return false
    val host = uri.host?.lowercase() ?: return false
    val isYouTubeHost = host == "youtu.be" || host == "youtube.com" ||
      host.endsWith(".youtube.com")
    return isYouTubeHost && extractYouTubeId(raw) != null
  }

  fun fetchDownloaderInfo() {
    val url = _downloaderState.value.urlInput.trim()
    if (!isValidYouTubeUrl(url)) {
      _downloaderState.update { it.copy(errorMessage = "Enter a valid YouTube video or Shorts URL.") }
      return
    }
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    downloaderJob?.cancel()
    downloaderJob = viewModelScope.launch {
      _downloaderState.update {
        it.copy(
          isLoadingInfo = true,
          status = TaskProgressStatus.IDLE,
          progress = 0f,
          durationSeconds = 0,
          durationLabel = "",
          downloadedUri = null,
          downloadedFileName = null,
          statusMessage = "Checking available formats…",
          errorMessage = null,
          formats = emptyList(),
          selectedFormat = null,
        )
      }
      try {
        val info = YoutubeDlEngine.getInfo(getApplication<Application>(), url)
        val clipStart = SampleKlyroCatalog.parseTimestampToSeconds(_downloaderState.value.startTimestamp)
        val clipEnd = SampleKlyroCatalog.parseTimestampToSeconds(_downloaderState.value.endTimestamp)
        val clipDuration = if (clipStart != null && clipEnd != null && clipEnd > clipStart) clipEnd - clipStart else null
        val formats = YoutubeDlEngine.formatsFor(info, clipDuration)
        if (formats.isEmpty()) {
          _downloaderState.update {
            it.copy(
              isLoadingInfo = false,
              errorMessage = "No downloadable formats were returned for this video.",
              statusMessage = "No formats found.",
            )
          }
          return@launch
        }
        val duration = info.duration.coerceAtLeast(0)
        val qualityPreference = studioSettings.value.downloadQuality
        val requestedQuality = if (qualityPreference == "Last selected") {
          studioSettings.value.lastSelectedQuality
        } else qualityPreference
        val requestedHeight = requestedQuality.filter(Char::isDigit).toIntOrNull() ?: 720
        val preferAudio = requestedQuality.contains("M4A", ignoreCase = true)
        val preferred = when {
          preferAudio -> formats.firstOrNull { it.isAudioOnly }
          else -> formats.filter { !it.isAudioOnly &&
            (Regex("^(\\d+)p").find(it.label)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0) <= requestedHeight
          }.maxByOrNull { Regex("^(\\d+)p").find(it.label)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0 }
        }
        _downloaderState.update {
          it.copy(
            isLoadingInfo = false,
            title = info.title ?: info.fulltitle ?: it.title.ifBlank { "YouTube video" },
            durationSeconds = duration,
            durationLabel = if (duration > 0) formatVideoDuration(duration) else "Duration unavailable",
            formats = formats,
            selectedFormat = preferred ?: formats.firstOrNull { !it.isAudioOnly } ?: formats.first(),
            statusMessage = "${formats.size} real formats extracted.",
          )
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _downloaderState.update {
          it.copy(
            errorMessage = conciseDownloaderError(error, "Could not extract video formats."),
            statusMessage = "Format extraction failed.",
          )
        }
      } finally {
        _downloaderState.update { it.copy(isLoadingInfo = false) }
      }
    }
  }

  private var activeDownloaderProcessId: String? = null

  fun startDownloaderDownload() {
    val current = _downloaderState.value
    val url = current.urlInput.trim()
    val qualityPreference = studioSettings.value.downloadQuality
    val requestedQuality = if (qualityPreference == "Last selected") {
      studioSettings.value.lastSelectedQuality
    } else qualityPreference
    val requestedHeight = requestedQuality.filter(Char::isDigit).toIntOrNull() ?: 720
    val preferAudio = requestedQuality.contains("M4A", ignoreCase = true)
    val fallbackSelector = if (preferAudio) "bestaudio[ext=m4a]" else
      "bestvideo[ext=mp4][height<=$requestedHeight]+bestaudio[ext=m4a]/best[ext=mp4][height<=$requestedHeight]/best[height<=$requestedHeight]"
    val format = current.selectedFormat ?: DownloadFormat(
      id = "default-$requestedHeight",
      selector = fallbackSelector,
      label = if (preferAudio) "M4A Audio" else "${requestedHeight}p",
      spec = if (preferAudio) "M4A" else "MP4",
      estimatedSize = "Fetch qualities for an estimate",
      bitrateLabel = "Capped at ${if (preferAudio) "audio" else "${requestedHeight}p"}",
      isAudioOnly = preferAudio,
    )
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    if (!isValidYouTubeUrl(url)) {
      _downloaderState.update { it.copy(errorMessage = "Enter a valid YouTube video or Shorts URL.") }
      return
    }

    val startRaw = current.startTimestamp.trim()
    val endRaw = current.endTimestamp.trim()
    if (startRaw.isBlank() != endRaw.isBlank()) {
      _downloaderState.update { it.copy(errorMessage = "Enter both start and end times, or leave both blank for the full video.") }
      return
    }
    var start = ""
    var end = ""
    if (startRaw.isNotBlank()) {
      val startSeconds = SampleKlyroCatalog.parseTimestampToSeconds(startRaw)
      val endSeconds = SampleKlyroCatalog.parseTimestampToSeconds(endRaw)
      if (startSeconds == null || endSeconds == null || endSeconds <= startSeconds) {
        _downloaderState.update { it.copy(errorMessage = "Use valid MM:SS or HH:MM:SS times. End must be after start.") }
        return
      }
      if (current.durationSeconds > 0 && endSeconds > current.durationSeconds) {
        _downloaderState.update { it.copy(errorMessage = "The end time exceeds the video duration.") }
        return
      }
      start = formatYtDlpTimestamp(startSeconds)
      end = formatYtDlpTimestamp(endSeconds)
    }

    downloaderJob?.cancel()
    val processId = UUID.randomUUID().toString()
    activeDownloaderProcessId = processId
    downloaderJob = viewModelScope.launch {
      _downloaderState.update {
        it.copy(
          status = TaskProgressStatus.RUNNING,
          progress = 0f,
          speedLabel = "—",
          etaLabel = "--",
          downloadedLabel = "Starting…",
          downloadedUri = null,
          downloadedFileName = null,
          errorMessage = null,
          statusMessage = "Starting yt-dlp…",
        )
      }
      try {
        val result = YoutubeDlEngine.download(
          context = getApplication<Application>(),
          url = url,
          format = format,
          startTimestamp = start,
          endTimestamp = end,
          processId = processId,
        ) { progress, eta, line ->
          val speedMatch = Regex("""at\s+([0-9.]+)\s*([KMG]i?B/s)""").find(line)
          val speed = speedMatch?.let {
            val amount = it.groupValues[1].toDoubleOrNull() ?: 0.0
            val unit = it.groupValues[2]
            val mbps = when {
              unit.startsWith("G") -> amount * 1024.0
              unit.startsWith("K") -> amount / 1024.0
              else -> amount
            }
            String.format(Locale.US, "%.2f MB/s", mbps)
          }
          _downloaderState.update {
            it.copy(
              progress = (progress / 100f).coerceIn(0f, 1f),
              speedLabel = speed ?: it.speedLabel,
              etaLabel = formatDownloaderEta(eta),
              downloadedLabel = line.takeIf(String::isNotBlank)?.take(56) ?: it.downloadedLabel,
              statusMessage = "Downloading with yt-dlp and FFmpeg…",
            )
          }
        }
        activeDownloaderProcessId = null
        _downloaderState.update {
          it.copy(
            status = TaskProgressStatus.COMPLETED,
            progress = 1f,
            speedLabel = "Complete",
            etaLabel = "Done",
            downloadedLabel = result.fileName,
            downloadedUri = result.uri.toString(),
            downloadedFileName = result.fileName,
            statusMessage = "Saved to your KLYRO media folder.",
          )
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        _downloaderState.update {
          if (it.status == TaskProgressStatus.RUNNING) it.copy(
            status = TaskProgressStatus.CANCELLED,
            speedLabel = "—",
            etaLabel = "--",
            statusMessage = "Download cancelled.",
          ) else it
        }
        throw cancelled
      } catch (cancelled: com.yausername.youtubedl_android.YoutubeDL.CanceledException) {
        _downloaderState.update {
          it.copy(
            status = TaskProgressStatus.CANCELLED,
            speedLabel = "—",
            etaLabel = "--",
            statusMessage = "Download cancelled.",
          )
        }
      } catch (error: Exception) {
        _downloaderState.update {
          it.copy(
            status = TaskProgressStatus.FAILED,
            errorMessage = conciseDownloaderError(error, "Download failed."),
            statusMessage = "Download failed.",
          )
        }
      } finally {
        activeDownloaderProcessId = null
        _downloaderState.update { it.copy(isLoadingInfo = false) }
      }
    }
  }

  private fun conciseDownloaderError(error: Throwable, fallback: String): String {
    val raw = generateSequence(error) { it.cause }
      .mapNotNull { it.message }
      .firstOrNull { it.isNotBlank() }
      ?: return fallback
    val clean = raw
      .replace(Regex("\u001B\\[[;\\d]*m"), "")
      .lineSequence()
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .toList()
    val diagnostic = clean.lastOrNull { it.contains("ERROR:", ignoreCase = true) }
      ?.substringAfter("ERROR:", "")
      ?.trim()
      ?.takeIf { it.isNotBlank() }
      ?: clean.lastOrNull()
      ?: return fallback
    val normalized = diagnostic.lowercase()
    return when {
      "video unavailable" in normalized || "unavailable" in normalized ->
        "This video is unavailable. Check the link or try another video."
      "private video" in normalized || "private" in normalized ->
        "This video is private and cannot be downloaded."
      "sign in to confirm your age" in normalized || "age-restricted" in normalized ->
        "This video has an age restriction and cannot be downloaded here."
      "timed out" in normalized || "timeout" in normalized ->
        "The connection timed out. Check your internet and try again."
      "unsupported url" in normalized ->
        "This link is not supported. Use a YouTube video or Shorts URL."
      else -> diagnostic.take(220)
    }
  }

  fun cancelDownloaderDownload() {
    val processId = activeDownloaderProcessId
    if (processId != null) YoutubeDlEngine.cancel(processId)
    downloaderJob?.cancel()
    activeDownloaderProcessId = null
    _downloaderState.update {
      it.copy(
        status = TaskProgressStatus.CANCELLED,
        speedLabel = "—",
        etaLabel = "--",
        statusMessage = "Download cancelled.",
      )
    }
  }

  fun loadDownloaderResultIntoEditor() {
    val state = _downloaderState.value
    val uri = state.downloadedUri
    if (state.selectedFormat?.isAudioOnly == true) {
      _downloaderState.update { it.copy(errorMessage = "Audio-only downloads cannot be opened in the video editor.") }
      return
    }
    if (uri.isNullOrBlank()) {
      _downloaderState.update { it.copy(errorMessage = "The downloaded file could not be opened.") }
      return
    }
    val start = SampleKlyroCatalog.parseTimestampToSeconds(state.startTimestamp)
    val end = SampleKlyroCatalog.parseTimestampToSeconds(state.endTimestamp)
    val duration = (if (start != null && end != null && end > start) {
      end - start
    } else {
      state.durationSeconds
    }).takeIf { it > 0 } ?: 60
    _editorState.update {
      LocalEditorState(
        clipTitle = state.downloadedFileName ?: "KLYRO_Download.mp4",
        sourceDescription = "Downloaded from YouTube • ${state.selectedFormat?.label ?: "Media"}",
        pickedVideoUri = uri,
        totalDurationSeconds = duration,
        trimStartSeconds = 0f,
        trimEndSeconds = duration.toFloat(),
        playheadSeconds = 0f,
        aspectRatio = defaultEditorAspectRatio(),
      )
    }
    loadEditorMetadata(uri)
  }

  private fun defaultEditorAspectRatio(): AspectRatioOption =
    if (studioSettings.value.editorAspectRatio == "9:16") AspectRatioOption.PORTRAIT_9_16
    else AspectRatioOption.ORIGINAL

  private fun formatYtDlpTimestamp(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return "%02d:%02d:%02d".format(hours, minutes, remainder)
  }

  private fun formatVideoDuration(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, remainder)
    else "%02d:%02d".format(minutes, remainder)
  }

  private fun formatDownloaderEta(seconds: Long): String {
    if (seconds < 0L) return "--"
    val safe = seconds.coerceAtMost(99L * 3600L + 59L * 60L + 59L)
    return if (safe >= 3600L) "%d:%02d:%02d".format(safe / 3600L, (safe % 3600L) / 60L, safe % 60L)
    else "%02d:%02d".format(safe / 60L, safe % 60L)
  }

  // --- Local Video Editor ---

  fun openProjectInEditor(project: RecentProject) {
    playbackJob?.cancel()
    val duration = project.durationSeconds.coerceAtLeast(1)
    _editorState.update {
      LocalEditorState(
        clipTitle = project.title,
        sourceDescription = "Movies/KLYRO • ${project.resolution} • ${project.fileSizeLabel}",
        pickedVideoUri = project.id,
        previewRes = project.thumbnailRes,
        totalDurationSeconds = duration,
        trimStartSeconds = 0f,
        trimEndSeconds = duration.toFloat(),
        playheadSeconds = 0f,
        aspectRatio = project.aspectRatio,
      )
    }
    loadEditorMetadata(project.id)
  }

  fun onDeviceVideoPicked(uriString: String, displayName: String?) {
    playbackJob?.cancel()
    val safeName = displayName?.ifBlank { null } ?: "Device_Clip_${uriString.takeLast(6)}.mp4"
    _editorState.update {
      LocalEditorState(
        clipTitle = safeName,
        sourceDescription = "Device Photo Picker URI attached (preview canvas)",
        pickedVideoUri = uriString,
        totalDurationSeconds = 60,
        trimStartSeconds = 0f,
        trimEndSeconds = 60f,
        aspectRatio = defaultEditorAspectRatio(),
      )
    }
    loadEditorMetadata(uriString)
  }

  private fun loadEditorMetadata(uriString: String) {
    viewModelScope.launch(Dispatchers.IO) {
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(getApplication<Application>(), Uri.parse(uriString))
        val duration = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.div(1000L) ?: return@launch)
          .toInt().coerceAtLeast(1)
        _editorState.update { current ->
          if (current.pickedVideoUri != uriString) current else current.copy(
            totalDurationSeconds = duration,
            trimStartSeconds = current.trimStartSeconds.coerceAtMost((duration - 1).coerceAtLeast(0).toFloat()),
            trimEndSeconds = duration.toFloat(),
          )
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        // The selected URI remains available; export reports the source error.
      } finally {
        retriever.release()
      }
    }
  }

  fun toggleEditorPlayback() {
    val currentlyPlaying = _editorState.value.isPlaying
    if (currentlyPlaying) {
      playbackJob?.cancel()
      _editorState.update { it.copy(isPlaying = false) }
    } else {
      _editorState.update { it.copy(isPlaying = true) }
      playbackJob?.cancel()
      playbackJob =
        viewModelScope.launch {
          while (true) {
            delay(100L)
            _editorState.update { state ->
              val next = state.playheadSeconds + 0.1f
              val wrapped = if (next >= state.trimEndSeconds) state.trimStartSeconds else next
              state.copy(playheadSeconds = wrapped)
            }
          }
        }
    }
  }

  fun updateTrimRange(start: Float, end: Float) {
    _editorState.update { state ->
      val safeStart = start.coerceIn(0f, state.totalDurationSeconds.toFloat() - 2f)
      val safeEnd = end.coerceIn(safeStart + 2f, state.totalDurationSeconds.toFloat())
      val clampedPlayhead = state.playheadSeconds.coerceIn(safeStart, safeEnd)
      state.copy(
        trimStartSeconds = safeStart,
        trimEndSeconds = safeEnd,
        playheadSeconds = clampedPlayhead,
      )
    }
  }

  fun updateAspectRatio(option: AspectRatioOption) {
    _editorState.update { it.copy(aspectRatio = option) }
  }

  fun updateCropZoom(zoom: Float) {
    _editorState.update { it.copy(cropZoom = zoom.coerceIn(1f, 2.5f)) }
  }

  fun updateCropOffset(x: Float, y: Float) {
    _editorState.update {
      it.copy(
        cropOffsetX = x.coerceIn(-1f, 1f),
        cropOffsetY = y.coerceIn(-1f, 1f),
      )
    }
  }

  fun resetCrop() {
    _editorState.update { it.copy(cropZoom = 1.0f, cropOffsetX = 0f, cropOffsetY = 0f) }
  }

  fun toggleRuleOfThirds() {
    _editorState.update { it.copy(showRuleOfThirds = !it.showRuleOfThirds) }
  }

  // --- Export Pipeline ---

  @OptIn(UnstableApi::class)
  fun prepareExportFromEditor() {
    playbackJob?.cancel()
    _editorState.update { it.copy(isPlaying = false) }
    startExport()
  }

  @OptIn(UnstableApi::class)
  fun startExport() {
    val editor = _editorState.value
    val source = editor.pickedVideoUri?.takeIf(String::isNotBlank)
    if (source == null) {
      _exportState.update {
        it.copy(stage = ExportStage.CANCELLED, progress = 0f, targetPath = "Select or import a real video before exporting.")
      }
      return
    }
    exportJob?.cancel()
    val outName = "KLYRO_${editor.clipTitle.substringBeforeLast(".")}_cut.mp4"
    EditorExportOptions.lastExportUri = null
    _exportState.value = ExportState(
      fileName = outName,
      aspectRatio = editor.aspectRatio,
      trimSummary = "${SampleKlyroCatalog.formatSeconds(editor.trimStartSeconds.toInt())} → ${SampleKlyroCatalog.formatSeconds(editor.trimEndSeconds.toInt())}",
      cropSummary = if (editor.aspectRatio == AspectRatioOption.PORTRAIT_9_16) {
        "9:16 • ${if (EditorExportOptions.verticalCrop) "Crop" else "Pad"} • ${EditorExportOptions.playbackSpeed}x"
      } else "${editor.aspectRatio.label} • ${EditorExportOptions.playbackSpeed}x",
      stage = ExportStage.PREPARING,
      progress = 0f,
      savedToMoviesFolder = false,
      targetPath = "Movies/KLYRO/$outName",
      shareTriggered = false,
    )
    exportJob = viewModelScope.launch {
      try {
        _exportState.update { it.copy(stage = ExportStage.APPLYING_EDITS) }
        val result = videoEditorEngine.export(
          VideoEditRequest(
            sourceUri = Uri.parse(source),
            outputName = outName,
            trimStartMs = (editor.trimStartSeconds * 1000f).toLong(),
            trimEndMs = (editor.trimEndSeconds * 1000f).toLong(),
            mute = EditorExportOptions.muteAudio,
            speed = EditorExportOptions.playbackSpeed,
            verticalNineSixteen = editor.aspectRatio == AspectRatioOption.PORTRAIT_9_16,
            verticalCrop = EditorExportOptions.verticalCrop,
          ),
        ) { progress ->
          _exportState.update {
            it.copy(
              stage = when {
                progress < 15 -> ExportStage.PREPARING
                progress < 55 -> ExportStage.APPLYING_EDITS
                progress < 100 -> ExportStage.ENCODING
                else -> ExportStage.COMPLETED
              },
              progress = (progress / 100f).coerceIn(0f, 1f),
            )
          }
        }
        EditorExportOptions.lastExportUri = result.uri.toString()
        _exportState.update {
          it.copy(stage = ExportStage.COMPLETED, progress = 1f, savedToMoviesFolder = true)
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _exportState.update {
          it.copy(stage = ExportStage.CANCELLED, progress = 0f, savedToMoviesFolder = false,
            targetPath = error.message?.takeIf(String::isNotBlank) ?: "Video export failed.")
        }
      }
    }
  }

  fun cancelExport() {
    videoEditorEngine.cancel()
    exportJob?.cancel()
    _exportState.update { it.copy(stage = ExportStage.CANCELLED, progress = 0f, savedToMoviesFolder = false) }
  }

  fun markSavedToMoviesKlyro() {
    _exportState.update { it.copy(savedToMoviesFolder = EditorExportOptions.lastExportUri != null) }
  }

  fun markShareTriggered() {
    _exportState.update { it.copy(shareTriggered = true) }
  }
}
