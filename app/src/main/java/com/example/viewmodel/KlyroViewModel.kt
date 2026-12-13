package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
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
import com.example.model.Mp4ImporterState
import com.example.model.RecentProject
import com.example.model.SampleKlyroCatalog
import com.example.model.TaskProgressStatus
import com.example.model.DownloadFormat
import com.example.model.YouTubePlannerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Central state holder for the KLYRO UI prototype.
 *
 * YouTube extraction and downloads use youtubedl-android; the remaining prototype workflows
 * retain their existing simulation behavior.
 */
class KlyroViewModel(application: Application) : AndroidViewModel(application) {

  private val appearanceDataStore = AppearanceDataStore(application)
  val appearancePreferences = appearanceDataStore.preferences.stateIn(
    viewModelScope, SharingStarted.Eagerly, AppearancePreferences(),
  )

  fun setAppearanceTheme(themeId: String) {
    viewModelScope.launch { appearanceDataStore.setTheme(themeId) }
  }

  fun setAppearanceColorMode(colorModeId: String) {
    viewModelScope.launch { appearanceDataStore.setColorMode(colorModeId) }
  }

  private val _recentProjects = MutableStateFlow(SampleKlyroCatalog.recentProjects)
  val recentProjects: StateFlow<List<RecentProject>> = _recentProjects.asStateFlow()

  private val _plannerState = MutableStateFlow(YouTubePlannerState())
  val plannerState: StateFlow<YouTubePlannerState> = _plannerState.asStateFlow()

  private val _downloaderState = MutableStateFlow(DownloaderState())
  val downloaderState: StateFlow<DownloaderState> = _downloaderState.asStateFlow()

  private val _mp4State = MutableStateFlow(Mp4ImporterState())
  val mp4State: StateFlow<Mp4ImporterState> = _mp4State.asStateFlow()

  private val _editorState = MutableStateFlow(LocalEditorState())
  val editorState: StateFlow<LocalEditorState> = _editorState.asStateFlow()

  private val _exportState = MutableStateFlow(ExportState())
  val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

  private var downloaderJob: Job? = null
  private var mp4Job: Job? = null
  private var playbackJob: Job? = null
  private var exportJob: Job? = null

  // --- YouTube Planner ---

  fun updatePlannerUrl(url: String) {
    _plannerState.update { it.copy(urlInput = url, errorMessage = null) }
  }

  fun updatePlannerStart(timestamp: String) {
    _plannerState.update { it.copy(startTimestamp = timestamp, errorMessage = null) }
  }

  fun updatePlannerEnd(timestamp: String) {
    _plannerState.update { it.copy(endTimestamp = timestamp, errorMessage = null) }
  }

  fun togglePlannerPreviewPlayback() {
    _plannerState.update { it.copy(isPreviewPlaying = !it.isPreviewPlaying) }
  }

  fun applyPlannerSamplePreset(url: String, start: String, end: String, title: String) {
    _plannerState.update {
      it.copy(
        urlInput = url,
        startTimestamp = start,
        endTimestamp = end,
        previewTitle = title,
        generatedClipLink = null,
        errorMessage = null,
      )
    }
  }

  fun generateClipLink() {
    val current = _plannerState.value
    val trimmedUrl = current.urlInput.trim()
    if (trimmedUrl.isEmpty()) {
      _plannerState.update { it.copy(errorMessage = "Enter a YouTube URL to plan a clip.") }
      return
    }
    val startSec = SampleKlyroCatalog.parseTimestampToSeconds(current.startTimestamp)
    val endSec = SampleKlyroCatalog.parseTimestampToSeconds(current.endTimestamp)
    if (startSec == null || endSec == null) {
      _plannerState.update { it.copy(errorMessage = "Use mm:ss timestamps (e.g. 00:18 and 00:54).") }
      return
    }
    if (endSec <= startSec) {
      _plannerState.update { it.copy(errorMessage = "End timestamp must be after start timestamp.") }
      return
    }

    val videoId = extractYouTubeId(trimmedUrl)
    if (!isValidYouTubeUrl(trimmedUrl) || videoId == null) {
      _plannerState.update { it.copy(errorMessage = "Enter a valid YouTube video or Shorts URL.") }
      return
    }
    val clipLink = "https://youtu.be/$videoId?t=$startSec&end=$endSec"
    _plannerState.update {
      it.copy(
        generatedClipLink = clipLink,
        errorMessage = null,
      )
    }
  }

  fun sendClipToDownloader() {
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    downloaderJob?.cancel()
    val planner = _plannerState.value
    _downloaderState.update {
      it.copy(
        urlInput = planner.urlInput,
        startTimestamp = planner.startTimestamp,
        endTimestamp = planner.endTimestamp,
        title = "",
        durationSeconds = 0,
        durationLabel = "",
        formats = emptyList(),
        selectedFormat = null,
        isLoadingInfo = false,
        status = TaskProgressStatus.IDLE,
        progress = 0f,
        downloadedUri = null,
        downloadedFileName = null,
        errorMessage = null,
        statusMessage = "Clip range loaded from YouTube Planner. Fetch formats to continue.",
      )
    }
  }

  private fun extractYouTubeId(url: String): String? {
    val vParam = Regex("[?&]v=([A-Za-z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1)
    if (vParam != null) return vParam
    return Regex("(?:youtu\\.be/|youtube\\.com/(?:shorts|live|embed)/)([A-Za-z0-9_-]{6,})")
      .find(url)?.groupValues?.getOrNull(1)
  }

  // --- YouTube Downloader ---

  fun updateDownloaderUrl(url: String) {
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    downloaderJob?.cancel()
    _downloaderState.update {
      it.copy(
        urlInput = url,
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
        statusMessage = "Paste a YouTube link to get available formats.",
      )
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
          title = "",
          durationSeconds = 0,
          durationLabel = "",
          downloadedUri = null,
          downloadedFileName = null,
          statusMessage = "Extracting available formats…",
          errorMessage = null,
          formats = emptyList(),
          selectedFormat = null,
        )
      }
      try {
        val info = YoutubeDlEngine.getInfo(getApplication<Application>(), url)
        val formats = YoutubeDlEngine.formatsFor(info)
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
        _downloaderState.update {
          it.copy(
            isLoadingInfo = false,
            title = info.title ?: info.fulltitle ?: "YouTube video",
            durationSeconds = duration,
            durationLabel = if (duration > 0) formatVideoDuration(duration) else "Duration unavailable",
            formats = formats,
            selectedFormat = formats.firstOrNull { !it.isAudioOnly } ?: formats.first(),
            statusMessage = "${formats.size} real formats extracted.",
          )
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _downloaderState.update {
          it.copy(
            isLoadingInfo = false,
            errorMessage = error.message?.takeIf(String::isNotBlank) ?: "Could not extract video formats.",
            statusMessage = "Format extraction failed.",
          )
        }
      }
    }
  }

  private var activeDownloaderProcessId: String? = null

  fun startDownloaderDownload() {
    val current = _downloaderState.value
    val url = current.urlInput.trim()
    val format = current.selectedFormat
    if (_downloaderState.value.status == TaskProgressStatus.RUNNING) return
    if (!isValidYouTubeUrl(url)) {
      _downloaderState.update { it.copy(errorMessage = "Enter a valid YouTube video or Shorts URL.") }
      return
    }
    if (current.isLoadingInfo || format == null) {
      _downloaderState.update { it.copy(errorMessage = "Fetch formats and select a quality first.") }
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
          val speed = Regex("""at\s+([0-9.]+\s*[KMG]i?B/s)""").find(line)?.groupValues?.getOrNull(1)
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
        throw cancelled
      } catch (cancelled: com.yausername.youtubedl_android.YoutubeDL.CanceledException) {
        activeDownloaderProcessId = null
        _downloaderState.update {
          it.copy(
            status = TaskProgressStatus.CANCELLED,
            speedLabel = "—",
            etaLabel = "--",
            statusMessage = "Download cancelled.",
          )
        }
      } catch (error: Exception) {
        activeDownloaderProcessId = null
        _downloaderState.update {
          it.copy(
            status = TaskProgressStatus.FAILED,
            errorMessage = error.message?.takeIf(String::isNotBlank) ?: "Download failed.",
            statusMessage = "Download failed.",
          )
        }
      }
    }
  }

  fun cancelDownloaderDownload() {
    val processId = activeDownloaderProcessId
    if (processId != null) {
      viewModelScope.launch(Dispatchers.IO) { YoutubeDlEngine.cancel(processId) }
    }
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
        previewRes = R.drawable.img_preview_studio_desk_1797077794683,
        totalDurationSeconds = duration,
        trimStartSeconds = 0f,
        trimEndSeconds = duration.toFloat(),
        playheadSeconds = 0f,
      )
    }
  }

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

  // --- MP4 Importer ---

  fun updateMp4Url(url: String) {
    _mp4State.update { it.copy(urlInput = url) }
  }

  fun startMp4Import() {
    if (_mp4State.value.urlInput.isBlank()) return
    mp4Job?.cancel()
    mp4Job =
      viewModelScope.launch {
        _mp4State.update {
          it.copy(
            status = TaskProgressStatus.RUNNING,
            progress = 0.05f,
            downloadedMb = "3.2 MB",
            statusMessage = "Connecting to MP4 source (preview simulation)…",
          )
        }
        val steps = 20
        for (i in 1..steps) {
          delay(110L)
          val pct = i / steps.toFloat()
          _mp4State.update {
            it.copy(
              progress = pct,
              downloadedMb = "%.1f MB".format(pct * 64.8f),
              statusMessage =
                if (pct < 0.85f) "Buffering direct MP4 stream…" else "Validating MOOV atom & frames…",
            )
          }
        }
        _mp4State.update {
          it.copy(
            status = TaskProgressStatus.COMPLETED,
            progress = 1f,
            downloadedMb = "64.8 MB",
            statusMessage = "MP4 preview imported • Connect native OkHttp/MediaStore for live files",
          )
        }
      }
  }

  fun cancelMp4Import() {
    mp4Job?.cancel()
    _mp4State.update {
      it.copy(
        status = TaskProgressStatus.CANCELLED,
        progress = 0f,
        downloadedMb = "0.0 MB",
        statusMessage = "MP4 import cancelled",
      )
    }
  }

  fun loadMp4ResultIntoEditor() {
    val fileName =
      _mp4State.value.urlInput.substringAfterLast("/").substringBefore("?").ifBlank {
        "Imported_Stream.mp4"
      }
    _editorState.update {
      LocalEditorState(
        clipTitle = fileName,
        sourceDescription = "Direct MP4 Preview • 1080p • 64.8 MB",
        previewRes = R.drawable.img_preview_alpine_drone_1797077793773,
      )
    }
  }

  // --- Local Video Editor ---

  fun openProjectInEditor(project: RecentProject) {
    playbackJob?.cancel()
    _editorState.update {
      LocalEditorState(
        clipTitle = "${project.title.replace(" ", "_")}.mp4",
        sourceDescription = "${project.sourceLabel} • ${project.resolution} • ${project.fileSizeLabel}",
        previewRes = project.thumbnailRes,
        totalDurationSeconds = (project.durationSeconds + 24).coerceAtLeast(30),
        trimStartSeconds = 4f,
        trimEndSeconds = (project.durationSeconds + 4).toFloat(),
        playheadSeconds = 4f,
        aspectRatio = project.aspectRatio,
      )
    }
  }

  fun onDeviceVideoPicked(uriString: String, displayName: String?) {
    playbackJob?.cancel()
    val safeName = displayName?.ifBlank { null } ?: "Device_Clip_${uriString.takeLast(6)}.mp4"
    _editorState.update {
      LocalEditorState(
        clipTitle = safeName,
        sourceDescription = "Device Photo Picker URI attached (preview canvas)",
        pickedVideoUri = uriString,
        previewRes = R.drawable.img_preview_cyber_city_1797077794857,
      )
    }
  }

  fun loadSampleClipInEditor(index: Int) {
    val project = _recentProjects.value[index % _recentProjects.value.size]
    openProjectInEditor(project)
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

  fun prepareExportFromEditor() {
    playbackJob?.cancel()
    _editorState.update { it.copy(isPlaying = false) }
    val ed = _editorState.value
    val startStr = SampleKlyroCatalog.formatSeconds(ed.trimStartSeconds.toInt())
    val endStr = SampleKlyroCatalog.formatSeconds(ed.trimEndSeconds.toInt())
    val duration = (ed.trimEndSeconds - ed.trimStartSeconds).toInt().coerceAtLeast(1)
    val baseName = ed.clipTitle.substringBeforeLast(".")
    val outName = "KLYRO_${baseName}_cut.mp4"
    _exportState.value =
      ExportState(
        fileName = outName,
        aspectRatio = ed.aspectRatio,
        trimSummary = "$startStr → $endStr (${duration}s)",
        cropSummary = "%.2fx • Offset (%.0f%%, %.0f%%)".format(
          ed.cropZoom,
          ed.cropOffsetX * 100,
          ed.cropOffsetY * 100,
        ),
        stage = ExportStage.IDLE,
        progress = 0f,
        savedToMoviesFolder = false,
        targetPath = "Movies/KLYRO/$outName",
        shareTriggered = false,
      )
    startSimulatedExport()
  }

  fun startSimulatedExport() {
    exportJob?.cancel()
    exportJob =
      viewModelScope.launch {
        _exportState.update {
          it.copy(
            stage = ExportStage.PREPARING,
            progress = 0.05f,
            savedToMoviesFolder = false,
            shareTriggered = false,
          )
        }
        val totalSteps = 30
        for (i in 1..totalSteps) {
          delay(95L)
          val pct = i / totalSteps.toFloat()
          val stage =
            when {
              pct < 0.25f -> ExportStage.PREPARING
              pct < 0.6f -> ExportStage.APPLYING_EDITS
              pct < 1f -> ExportStage.ENCODING
              else -> ExportStage.COMPLETED
            }
          _exportState.update { it.copy(stage = stage, progress = pct) }
        }
        _exportState.update {
          it.copy(stage = ExportStage.COMPLETED, progress = 1f)
        }
      }
  }

  fun cancelExport() {
    exportJob?.cancel()
    _exportState.update { it.copy(stage = ExportStage.CANCELLED, progress = 0f) }
  }

  fun markSavedToMoviesKlyro() {
    // TODO(Native Integration): Persist rendered MP4 via MediaStore.Video.Media with RELATIVE_PATH = Environment.DIRECTORY_MOVIES + "/KLYRO"
    _exportState.update { it.copy(savedToMoviesFolder = true) }
  }

  fun markShareTriggered() {
    _exportState.update { it.copy(shareTriggered = true) }
  }
}
