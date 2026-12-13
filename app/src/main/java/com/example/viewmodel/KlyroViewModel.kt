package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import com.example.data.AspectFormat
import com.example.data.ClipExportResult
import com.example.data.ClipProcessingManager
import com.example.data.MediaRepository
import com.example.domain.YouTubeParser
import com.maglev.engine.MaglevDownloadState
import com.maglev.engine.MaglevDownloaderEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import java.io.File
import java.util.Locale
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.ExportResolution
import com.example.model.ExportStage
import com.example.model.ExportState
import com.example.model.LocalEditorState
import com.example.model.MaglevDownloaderState
import com.example.model.MaglevQuality
import com.example.model.Mp4ImporterState
import com.example.model.RecentProject
import com.example.model.SampleKlyroCatalog
import com.example.model.TaskProgressStatus
import com.example.model.YouTubePlannerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central state holder for KLYRO's Compose interface and native media workflows.
 * Maglev handles supported video-page downloads; MediaRepository handles authorized
 * direct HTTPS MP4 imports, metadata, Media3 editing/export, and MediaStore saving.
 */
class KlyroViewModel(application: Application) : AndroidViewModel(application) {
  private val mediaRepository = MediaRepository(application.applicationContext)
  private val clipProcessingManager = ClipProcessingManager(mediaRepository)
  private var latestImportedUri: Uri? = null
  private var latestExport: ClipExportResult? = null
  private var activeMaglevDownloadId: String? = null
  private var resolvedMaglevInfo: com.maglev.engine.MaglevMediaInfo? = null
  private var resolvedMaglevUrl: String? = null
  private var pendingClipStartSeconds: Float? = null
  private var pendingClipEndSeconds: Float? = null
  private var formatRequestSequence: Long = 0L

  private val _recentProjects = MutableStateFlow(SampleKlyroCatalog.recentProjects)
  val recentProjects: StateFlow<List<RecentProject>> = _recentProjects.asStateFlow()

  private val _plannerState = MutableStateFlow(YouTubePlannerState())
  val plannerState: StateFlow<YouTubePlannerState> = _plannerState.asStateFlow()

  private val _maglevState = MutableStateFlow(MaglevDownloaderState())
  val maglevState: StateFlow<MaglevDownloaderState> = _maglevState.asStateFlow()

  private val _mp4State = MutableStateFlow(Mp4ImporterState())
  val mp4State: StateFlow<Mp4ImporterState> = _mp4State.asStateFlow()

  private val _editorState = MutableStateFlow(LocalEditorState())
  val editorState: StateFlow<LocalEditorState> = _editorState.asStateFlow()

  private val _exportState = MutableStateFlow(ExportState())
  val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

  private var maglevJob: Job? = null
  private var mp4Job: Job? = null
  private var playbackJob: Job? = null
  private var exportJob: Job? = null

  private fun loadLocalVideo(uri: Uri, overrideName: String? = null) {
    viewModelScope.launch {
      try {
        val metadata = mediaRepository.extractVideoMetadata(uri)
        val durationSeconds = (metadata.durationMs / 1000f).coerceAtLeast(1f)
        val requestedStart = pendingClipStartSeconds
        val requestedEnd = pendingClipEndSeconds
        pendingClipStartSeconds = null
        pendingClipEndSeconds = null
        val safeStart = (requestedStart ?: 0f).coerceIn(0f, (durationSeconds - 0.5f).coerceAtLeast(0f))
        val safeEnd = (requestedEnd ?: durationSeconds).coerceIn(safeStart + 0.5f, durationSeconds)
        _editorState.update { state ->
          state.copy(
            clipTitle = overrideName ?: metadata.displayName,
            sourceDescription = "Local video • " + metadata.width + "×" + metadata.height,
            pickedVideoUri = uri.toString(),
            totalDurationSeconds = durationSeconds.toInt().coerceAtLeast(1),
            trimStartSeconds = safeStart,
            trimEndSeconds = safeEnd,
            playheadSeconds = 0f,
            isPlaying = false
          )
        }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _editorState.update {
          it.copy(sourceDescription = "Could not open video: " + (error.message ?: "Unsupported file"))
        }
      }
    }
  }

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
    if (videoId == null) {
      _plannerState.update { it.copy(errorMessage = "Enter a valid YouTube video URL.") }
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

  fun sendClipToMaglev() {
    if (_maglevState.value.status == TaskProgressStatus.RUNNING || _maglevState.value.isResolvingFormats) {
      _plannerState.update { it.copy(errorMessage = "Finish or cancel the current Maglev task before changing the clip source.") }
      return
    }
    val planner = _plannerState.value
    val start = SampleKlyroCatalog.parseTimestampToSeconds(planner.startTimestamp)
    val end = SampleKlyroCatalog.parseTimestampToSeconds(planner.endTimestamp)
    if (start == null || end == null || end <= start || extractYouTubeId(planner.urlInput) == null) {
      _plannerState.update { it.copy(errorMessage = "Enter a valid YouTube URL and a valid start/end range first.") }
      return
    }
    val targetUrl = planner.urlInput.trim()
    val cachedFormatsMatch = resolvedMaglevUrl == targetUrl
    if (!cachedFormatsMatch) {
      resolvedMaglevInfo = null
      resolvedMaglevUrl = null
    }
    formatRequestSequence++
    pendingClipStartSeconds = start.toFloat()
    pendingClipEndSeconds = end.toFloat()
    _maglevState.update { state ->
      state.copy(
        urlInput = targetUrl,
        // Clip estimates must be recalculated for the newly selected time range.
        availableQualities = emptyList(),
        audioOnlyAvailable = if (cachedFormatsMatch) state.audioOnlyAvailable else false,
        resolvedTitle = if (cachedFormatsMatch) state.resolvedTitle else "",
        selectedQualityHeight = if (cachedFormatsMatch) state.selectedQualityHeight ?: 1080 else 1080,
        status = TaskProgressStatus.IDLE,
        progress = 0f,
        isClipProcessing = false,
        clipRangeLabel = "${planner.startTimestamp} → ${planner.endTimestamp} (${end - start}s)",
        statusMessage = "Clip range ready. Maglev will download the source, then extract the selected section.",
      )
    }
  }

  private fun extractYouTubeId(url: String): String? =
    YouTubeParser.extractYouTubeId(url)

  // --- Maglev Downloader ---

  fun prepareFullVideoDownload() {
    if (_maglevState.value.status == TaskProgressStatus.RUNNING || _maglevState.value.isResolvingFormats) return
    pendingClipStartSeconds = null
    pendingClipEndSeconds = null
    formatRequestSequence++
    _maglevState.update { it.copy(
      availableQualities = emptyList(),
      clipRangeLabel = null,
      isClipProcessing = false,
      selectedQualityHeight = it.selectedQualityHeight ?: 1080,
      status = TaskProgressStatus.IDLE,
      progress = 0f,
      statusMessage = "Full-video mode. Check qualities to load full-video sizes."
    ) }
  }

  fun updateMaglevUrl(url: String) {
    if (_maglevState.value.status == TaskProgressStatus.RUNNING || _maglevState.value.isResolvingFormats) return
    if (url.trim() != resolvedMaglevUrl) {
      formatRequestSequence++
      pendingClipStartSeconds = null
      pendingClipEndSeconds = null
      resolvedMaglevInfo = null
      resolvedMaglevUrl = null
      _maglevState.update { it.copy(urlInput = url, availableQualities = emptyList(),
        audioOnlyAvailable = false, resolvedTitle = "", isClipProcessing = false, clipRangeLabel = null,
        statusMessage = "URL changed. Check the source to load its real qualities.") }
    } else _maglevState.update { it.copy(urlInput = url) }
  }

  fun selectMaglevQuality(height: Int?) {
    _maglevState.update { it.copy(selectedQualityHeight = height) }
  }

  private fun maglevSizeLabel(
    bytes: Long?,
    info: com.maglev.engine.MaglevMediaInfo,
    start: Float? = pendingClipStartSeconds,
    end: Float? = pendingClipEndSeconds,
  ): String {
    if (bytes == null) return "Size unknown"
    val sourceDuration = info.durationSec
    val isClipEstimate = start != null && end != null && end > start &&
      sourceDuration != null && sourceDuration > 0.0
    val displayBytes = if (isClipEstimate) {
      (bytes * (((end!! - start!!).toDouble() / sourceDuration!!).coerceIn(0.0, 1.0))).toLong()
    } else bytes
    val mb = displayBytes / 1_000_000.0
    val size = if (mb >= 1000) "%.1f GB".format(Locale.US, mb / 1000.0)
      else "%.1f MB".format(Locale.US, mb)
    return if (isClipEstimate) "≈ $size · clip est." else size
  }

  fun fetchMaglevFormats() {
    val url = _maglevState.value.urlInput.trim()
    if (url.isBlank() || !URLUtil.isValidUrl(url)) {
      _maglevState.update { it.copy(statusMessage = "Enter a valid video page URL first.") }
      return
    }
    maglevJob?.cancel()
    val requestId = ++formatRequestSequence
    val requestedClipStart = pendingClipStartSeconds
    val requestedClipEnd = pendingClipEndSeconds
    maglevJob = viewModelScope.launch {
      _maglevState.update { it.copy(isResolvingFormats = true, availableQualities = emptyList(), statusMessage = "Reading source formats from Maglev…") }
      val result = MaglevDownloaderEngine.fetchFormats(getApplication(), url)
      val info = result.getOrElse { error ->
        if (requestId == formatRequestSequence &&
          requestedClipStart == pendingClipStartSeconds &&
          requestedClipEnd == pendingClipEndSeconds
        ) {
          _maglevState.update { it.copy(isResolvingFormats = false, statusMessage = "Could not fetch formats: " + (error.message ?: "Unknown error")) }
        }
        return@launch
      }
      if (requestId != formatRequestSequence || requestedClipStart != pendingClipStartSeconds || requestedClipEnd != pendingClipEndSeconds) return@launch
      val videoOptions = info.options.filter { !it.audioOnly && it.height != null }
      val qualities = videoOptions.groupBy { it.height!! }.map { (height, options) ->
        val best = options.maxByOrNull { it.estBytes ?: 0L } ?: options.first()
        val size = maglevSizeLabel(best.estBytes, info, requestedClipStart, requestedClipEnd)
        MaglevQuality(height, size, "${best.ext.uppercase()} · ${if (best.requiresMux) "audio included" else "source format"}")
      }.sortedByDescending { it.height }
      val audioAvailable = info.options.any { it.audioOnly }
      if (qualities.isEmpty() && !audioAvailable) {
        _maglevState.update { it.copy(isResolvingFormats = false, statusMessage = "Maglev returned no downloadable video or audio formats for this source.") }
        return@launch
      }
      resolvedMaglevInfo = info
      resolvedMaglevUrl = url
      val previous = _maglevState.value.selectedQualityHeight
      val selected = qualities.firstOrNull { it.height == previous }?.height
        ?: qualities.firstOrNull { it.height <= 1080 }?.height ?: qualities.firstOrNull()?.height
      _maglevState.update { it.copy(isResolvingFormats = false, availableQualities = qualities,
        audioOnlyAvailable = audioAvailable, selectedQualityHeight = selected, resolvedTitle = info.title,
        statusMessage = "Found ${qualities.size} video quality option(s)" + if (audioAvailable) " and audio." else ".",
        status = TaskProgressStatus.IDLE, progress = 0f) }
    }
  }

  fun startMaglevDownload() {
    val url = _maglevState.value.urlInput.trim()
    if (url.isBlank() || !URLUtil.isValidUrl(url)) {
      _maglevState.update { it.copy(statusMessage = "Enter a valid video page URL first.") }
      return
    }
    maglevJob?.cancel()
    val requestId = ++formatRequestSequence
    maglevJob = viewModelScope.launch {
      var info = resolvedMaglevInfo
      if (info == null || resolvedMaglevUrl != url) {
        _maglevState.update { it.copy(isResolvingFormats = true, statusMessage = "Checking source formats before download…") }
        val result = MaglevDownloaderEngine.fetchFormats(getApplication(), url)
        info = result.getOrElse { error ->
          if (requestId == formatRequestSequence && _maglevState.value.urlInput.trim() == url) {
            _maglevState.update { it.copy(isResolvingFormats = false, statusMessage = "Could not fetch formats: " + (error.message ?: "Unknown error")) }
          }
          return@launch
        }
        if (requestId != formatRequestSequence || _maglevState.value.urlInput.trim() != url) return@launch
        resolvedMaglevInfo = info
        resolvedMaglevUrl = url
        val options = info.options.filter { !it.audioOnly && it.height != null }
        val qualities = options.groupBy { it.height!! }.map { (height, group) ->
          val best = group.maxByOrNull { it.estBytes ?: 0L } ?: group.first()
          val size = maglevSizeLabel(best.estBytes, info, pendingClipStartSeconds, pendingClipEndSeconds)
          MaglevQuality(height, size, "${best.ext.uppercase()} · ${if (best.requiresMux) "audio included" else "source format"}")
        }.sortedByDescending { it.height }
        val previous = _maglevState.value.selectedQualityHeight
        _maglevState.update { it.copy(isResolvingFormats = false, availableQualities = qualities,
          audioOnlyAvailable = info.options.any { it.audioOnly },
          selectedQualityHeight = qualities.firstOrNull { q -> q.height == previous }?.height
            ?: qualities.firstOrNull { it.height <= 1080 }?.height ?: qualities.firstOrNull()?.height,
          resolvedTitle = info.title) }
      }
      val selectedHeight = _maglevState.value.selectedQualityHeight
      val option = if (selectedHeight == null) info.options.firstOrNull { it.audioOnly }
        else info.options.filter { !it.audioOnly && it.height == selectedHeight }.maxByOrNull { it.estBytes ?: 0L }
      if (option == null) {
        _maglevState.update { it.copy(status = TaskProgressStatus.IDLE,
          statusMessage = "That exact quality is unavailable. Check qualities again and choose one shown.") }
        return@launch
      }
      _maglevState.update { it.copy(status = TaskProgressStatus.RUNNING, progress = 0f,
        speedLabel = "—", etaLabel = "—", downloadedLabel = "0 MB",
        statusMessage = "Starting ${selectedHeight?.let { "${it}p" } ?: "audio"} download for ${info.title}…") }
      MaglevDownloaderEngine.download(getApplication(), info, option, url).collect { item ->
        when (item) {
          MaglevDownloadState.Preparing -> _maglevState.update { it.copy(statusMessage = "Checking source and preparing the download…") }
          is MaglevDownloadState.Downloading -> {
            activeMaglevDownloadId = item.downloadId
            _maglevState.update { it.copy(progress = item.progress.coerceIn(0f, 1f),
              downloadedLabel = "%.1f MB".format(Locale.US, item.downloadedBytes / 1_000_000f),
              speedLabel = "%.1f MB/s".format(Locale.US, item.speedBps / 1_000_000f),
              etaLabel = "Downloading", statusMessage = "Downloading with Maglev…") }
          }
          is MaglevDownloadState.Waiting -> {
            activeMaglevDownloadId = item.downloadId
            _maglevState.update { it.copy(
              progress = item.progress,
              speedLabel = "0 MB/s",
              etaLabel = "Waiting",
              statusMessage = "Waiting for an available download slot…"
            ) }
          }
          is MaglevDownloadState.Paused -> {
            activeMaglevDownloadId = null
            val reason = when (item.reason) {
              "user" -> "Paused manually"
              "wifi_only", "network" -> "Paused by network rules"
              "vpn_only" -> "Waiting for the required VPN"
              "charging_only", "battery" -> "Paused by battery rules"
              "schedule" -> "Paused by download schedule"
              "offline" -> "Waiting for a network connection"
              "storage_full" -> "Paused because device storage is full"
              else -> "Paused by Maglev (${item.reason})"
            }
            _maglevState.update { it.copy(
              status = TaskProgressStatus.IDLE,
              progress = item.progress,
              speedLabel = "0 MB/s",
              etaLabel = "--",
              statusMessage = "${reason}. Fix the condition, then start the download again."
            ) }
          }
          is MaglevDownloadState.Muxing -> {
            activeMaglevDownloadId = item.downloadId
            _maglevState.update { it.copy(statusMessage = "Combining audio and video…") }
          }
          is MaglevDownloadState.Completed -> {
            activeMaglevDownloadId = null
            val sourceUri = Uri.fromFile(item.file)
            val requestedStart = pendingClipStartSeconds
            val requestedEnd = pendingClipEndSeconds
            if (requestedStart != null && requestedEnd != null) {
              _maglevState.update { it.copy(status = TaskProgressStatus.RUNNING, progress = 0.9f,
                isClipProcessing = true, statusMessage = "Source downloaded. Extracting your selected clip…") }
              try {
                val clip = clipProcessingManager.extractClip(
                  sourceUri = sourceUri,
                  startSeconds = requestedStart,
                  endSeconds = requestedEnd,
                  onProgress = { value ->
                    _maglevState.update { state -> state.copy(
                      progress = 0.9f + (value.coerceIn(0f, 1f) * 0.1f),
                      isClipProcessing = true,
                      statusMessage = "Extracting selected clip…"
                    ) }
                  }
                )
                item.file.delete()
                pendingClipStartSeconds = null
                pendingClipEndSeconds = null
                val clipUri = Uri.fromFile(clip.file)
                latestImportedUri = clipUri
                _maglevState.update { it.copy(status = TaskProgressStatus.COMPLETED, progress = 1f,
                  isClipProcessing = false, speedLabel = "0 MB/s", etaLabel = "Done",
                  downloadedLabel = "%.1f MB".format(Locale.US, clip.fileSizeBytes / 1_000_000f),
                  statusMessage = "Selected clip ready. Open it in the editor or export it.") }
                loadLocalVideo(clipUri, clip.fileName)
              } catch (_: TimeoutCancellationException) {
                latestImportedUri = sourceUri
                _maglevState.update { it.copy(status = TaskProgressStatus.COMPLETED, progress = 1f,
                  isClipProcessing = false, speedLabel = "0 MB/s", etaLabel = "Source downloaded",
                  downloadedLabel = "%.1f MB".format(Locale.US, item.file.length() / 1_000_000f),
                  statusMessage = "Clip extraction timed out. The original is available in the editor.") }
                loadLocalVideo(sourceUri, item.fileName)
              } catch (cancelled: CancellationException) {
                throw cancelled
              } catch (error: Exception) {
                latestImportedUri = sourceUri
                _maglevState.update { it.copy(status = TaskProgressStatus.COMPLETED, progress = 1f,
                  isClipProcessing = false, speedLabel = "0 MB/s", etaLabel = "Source downloaded",
                  downloadedLabel = "%.1f MB".format(Locale.US, item.file.length() / 1_000_000f),
                  statusMessage = "Clip extraction failed. The original is available with your selected trim range in the editor.") }
                loadLocalVideo(sourceUri, item.fileName)
              }
            } else {
              latestImportedUri = sourceUri
              _maglevState.update { it.copy(status = TaskProgressStatus.COMPLETED, progress = 1f,
                isClipProcessing = false, speedLabel = "0 MB/s", etaLabel = "Done",
                downloadedLabel = "%.1f MB".format(Locale.US, item.file.length() / 1_000_000f),
                statusMessage = "Download complete. Open it in the editor.") }
              loadLocalVideo(sourceUri, item.fileName)
            }
          }
          is MaglevDownloadState.Failed -> {
            activeMaglevDownloadId = null
            _maglevState.update { it.copy(status = TaskProgressStatus.IDLE, progress = 0f,
              statusMessage = "Maglev error (" + item.code + "): " + item.message) }
          }
          MaglevDownloadState.Cancelled -> {
            activeMaglevDownloadId = null
            _maglevState.update { it.copy(status = TaskProgressStatus.CANCELLED,
              progress = 0f, statusMessage = "Download cancelled.") }
          }
        }
      }
    }
  }

  fun cancelMaglevDownload() {
    maglevJob?.cancel()
    pendingClipStartSeconds = null
    pendingClipEndSeconds = null
    activeMaglevDownloadId?.let { MaglevDownloaderEngine.cancelDownload(it) }
    activeMaglevDownloadId = null
    _maglevState.update { it.copy(status = TaskProgressStatus.CANCELLED, progress = 0f, isClipProcessing = false,
      speedLabel = "0 MB/s", etaLabel = "--", statusMessage = "Download cancelled.") }
  }

  fun loadMaglevResultIntoEditor() {
    latestImportedUri?.let { uri ->
      if (_editorState.value.pickedVideoUri != uri.toString()) loadLocalVideo(uri)
    }
  }

  fun saveMaglevResultToDevice() {
    val sourceFile = latestImportedUri?.path?.let(::File)
    if (sourceFile == null || !sourceFile.exists()) {
      _maglevState.update { it.copy(statusMessage = "Downloaded file is no longer available. Download it again.") }
      return
    }
    if (_maglevState.value.isSavingToDevice || _maglevState.value.savedToDevice) return

    viewModelScope.launch {
      _maglevState.update { it.copy(isSavingToDevice = true, statusMessage = "Saving video to your device…") }
      try {
        val result = mediaRepository.saveClipToGallery(sourceFile, sourceFile.name)
        _maglevState.update { it.copy(isSavingToDevice = false, savedToDevice = true, statusMessage = result) }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _maglevState.update { it.copy(isSavingToDevice = false, statusMessage = "Could not save video: ${error.message ?: "Unknown error"}") }
      }
    }
  }

  // --- MP4 Importer ---

  fun updateMp4Url(url: String) {
    _mp4State.update { it.copy(urlInput = url) }
  }

  fun startMp4Import() {
    pendingClipStartSeconds = null
    pendingClipEndSeconds = null
    val raw = _mp4State.value.urlInput.trim()
    val uri = runCatching { Uri.parse(raw) }.getOrNull()
    if (uri == null || uri.scheme != "https" || !URLUtil.isValidUrl(raw)) {
      _mp4State.update { it.copy(status = TaskProgressStatus.IDLE,
        statusMessage = "Enter a valid direct HTTPS MP4 URL.") }
      return
    }
    if (raw.contains("youtube.com", true) || raw.contains("youtu.be", true)) {
      _mp4State.update { it.copy(status = TaskProgressStatus.IDLE,
        statusMessage = "Use a direct MP4 file URL, not a YouTube page URL.") }
      return
    }
    mp4Job?.cancel()
    mp4Job = viewModelScope.launch {
      _mp4State.update { it.copy(status = TaskProgressStatus.RUNNING, progress = 0f,
        downloadedMb = "0.0 MB", statusMessage = "Downloading authorized MP4…") }
      try {
        val file = mediaRepository.downloadDirectMp4(raw) { progress ->
          _mp4State.update { state ->
            state.copy(progress = progress ?: state.progress,
              statusMessage = if (progress == null) "Receiving MP4 data…" else "Downloading MP4…")
          }
        }
        val fileUri = Uri.fromFile(file)
        latestImportedUri = fileUri
        val sizeMb = file.length() / 1_000_000f
        _mp4State.update { it.copy(status = TaskProgressStatus.COMPLETED, progress = 1f,
          downloadedMb = "%.1f MB".format(Locale.US, sizeMb),
          totalMb = "%.1f MB".format(Locale.US, sizeMb),
          statusMessage = "MP4 imported successfully. Open it in the editor.") }
        loadLocalVideo(fileUri, file.name)
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _mp4State.update { it.copy(status = TaskProgressStatus.IDLE, progress = 0f,
          statusMessage = "Import failed: " + (error.message ?: "Network or file error")) }
      }
    }
  }

  fun cancelMp4Import() {
    mp4Job?.cancel()
    _mp4State.update { it.copy(status = TaskProgressStatus.CANCELLED,
      progress = 0f, statusMessage = "MP4 import cancelled.") }
  }

  fun loadMp4ResultIntoEditor() {
    latestImportedUri?.let { uri ->
      if (_editorState.value.pickedVideoUri != uri.toString()) loadLocalVideo(uri)
    }
  }

  // --- Local Video Editor ---

  fun openProjectInEditor(project: RecentProject) {
    pendingClipStartSeconds = null
    pendingClipEndSeconds = null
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
    pendingClipStartSeconds = null
    pendingClipEndSeconds = null
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
    latestImportedUri = uri
    loadLocalVideo(uri, displayName)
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

  fun updateExportResolution(option: ExportResolution) {
    _editorState.update { it.copy(exportResolution = option) }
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
    val baseName = ed.clipTitle.substringBeforeLast(".").replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "clip" }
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
        resolutionSummary = ed.exportResolution.label,
        stage = ExportStage.IDLE,
        progress = 0f,
        savedToMoviesFolder = false,
        targetPath = "Movies/KLYRO/$outName",
        shareTriggered = false,
      )
    startExport()
  }

  fun startExport() {
    val editor = _editorState.value
    val uri = editor.pickedVideoUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
    if (uri == null) {
      _exportState.update { it.copy(stage = ExportStage.CANCELLED, progress = 0f) }
      return
    }
    exportJob?.cancel()
    exportJob = viewModelScope.launch {
      _exportState.update { it.copy(stage = ExportStage.PREPARING, progress = 0f,
        savedToMoviesFolder = false, shareTriggered = false) }
      try {
        val metadata = mediaRepository.extractVideoMetadata(uri)
        val format = when (editor.aspectRatio) {
          AspectRatioOption.ORIGINAL -> AspectFormat.ORIGINAL
          AspectRatioOption.PORTRAIT_9_16 -> AspectFormat.RATIO_9_16
          AspectRatioOption.LANDSCAPE_16_9 -> AspectFormat.RATIO_16_9
          AspectRatioOption.SQUARE_1_1 -> AspectFormat.RATIO_1_1
        }
        val baseName = editor.clipTitle.substringBeforeLast(".").replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "clip" }
        val outputName = "KLYRO_" + baseName + "_cut.mp4"
        val result = mediaRepository.exportClip(
          sourceUri = uri,
          startMs = (editor.trimStartSeconds * 1000f).toLong(),
          endMs = (editor.trimEndSeconds * 1000f).toLong(),
          videoWidth = metadata.width,
          videoHeight = metadata.height,
          format = format,
          panFraction = 0.5f,
          cropZoom = editor.cropZoom,
          cropOffsetX = editor.cropOffsetX,
          cropOffsetY = editor.cropOffsetY,
          targetShortSide = editor.exportResolution.shortSide,
          onProgress = { progress ->
            val stage = when {
              progress < 0.2f -> ExportStage.PREPARING
              progress < 0.55f -> ExportStage.APPLYING_EDITS
              else -> ExportStage.ENCODING
            }
            _exportState.update { it.copy(stage = stage, progress = progress) }
          }
        )
        latestExport = result
        _exportState.update { it.copy(stage = ExportStage.COMPLETED, progress = 1f,
          fileName = outputName, targetPath = "Movies/KLYRO/" + outputName,
          resolutionSummary = "${minOf(result.width, result.height)}p • ${result.width}×${result.height}",
          exportedFilePath = result.file.absolutePath) }
      } catch (_: TimeoutCancellationException) {
        _exportState.update { it.copy(stage = ExportStage.CANCELLED, progress = 0f,
          savedToMoviesFolder = false) }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        _exportState.update { it.copy(stage = ExportStage.CANCELLED, progress = 0f,
          savedToMoviesFolder = false) }
      }
    }
  }

  fun cancelExport() {
    exportJob?.cancel()
    _exportState.update { it.copy(stage = ExportStage.CANCELLED, progress = 0f) }
  }

  fun markSavedToMoviesKlyro() {
    val result = latestExport ?: return
    viewModelScope.launch {
      try {
        mediaRepository.saveClipToGallery(result.file, _exportState.value.fileName)
        _exportState.update { state ->
          state.copy(savedToMoviesFolder = true,
            targetPath = "Movies/KLYRO/" + state.fileName)
        }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        _exportState.update { it.copy(savedToMoviesFolder = false) }
      }
    }
  }

  fun markShareTriggered() {
    _exportState.update { it.copy(shareTriggered = true) }
  }
}
