package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

data class DownloadFormat(
  val id: String,
  val selector: String,
  val label: String,
  val spec: String,
  val estimatedSize: String,
  val bitrateLabel: String,
  val isAudioOnly: Boolean,
)

enum class AspectRatioOption(val label: String, val ratio: Float?, val badge: String) {
  ORIGINAL("Original", null, "SRC"),
  PORTRAIT_9_16("9:16", 9f / 16f, "REELS"),
  LANDSCAPE_16_9("16:9", 16f / 9f, "WIDE"),
  SQUARE_1_1("1:1", 1f, "FEED"),
}

enum class TaskProgressStatus {
  IDLE,
  RUNNING,
  COMPLETED,
  CANCELLED,
  FAILED,
}

data class RecentProject(
  val id: String,
  val title: String,
  val sourceLabel: String,
  val durationSeconds: Int,
  val resolution: String,
  val aspectRatio: AspectRatioOption,
  val updatedAt: String,
  @DrawableRes val thumbnailRes: Int,
  val fileSizeLabel: String,
)

data class YouTubePlannerState(
  val urlInput: String = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
  val startTimestamp: String = "00:18",
  val endTimestamp: String = "00:54",
  val generatedClipLink: String? = null,
  val previewTitle: String = "Shinjuku Rain Walk — 4K HDR Street Session",
  val previewChannel: String = "Kuroda Visuals • 04:12",
  val isPreviewPlaying: Boolean = false,
  val errorMessage: String? = null,
)

data class DownloaderState(
  val urlInput: String = "",
  val title: String = "",
  val durationSeconds: Int = 0,
  val durationLabel: String = "",
  val formats: List<DownloadFormat> = emptyList(),
  val selectedFormat: DownloadFormat? = null,
  val isLoadingInfo: Boolean = false,
  val startTimestamp: String = "",
  val endTimestamp: String = "",
  val errorMessage: String? = null,
  val downloadedUri: String? = null,
  val downloadedFileName: String? = null,
  val status: TaskProgressStatus = TaskProgressStatus.IDLE,
  val progress: Float = 0f,
  val speedLabel: String = "—",
  val etaLabel: String = "--",
  val downloadedLabel: String = "0 MB",
  val statusMessage: String = "Paste a YouTube link to get available formats.",
)

data class Mp4ImporterState(
  val urlInput: String = "https://cdn.klyro.studio/samples/alpine_twilight_1080p.mp4",
  val status: TaskProgressStatus = TaskProgressStatus.IDLE,
  val progress: Float = 0f,
  val downloadedMb: String = "0.0 MB",
  val totalMb: String = "64.8 MB",
  val statusMessage: String = "Paste a direct .mp4 stream URL to preview import",
)

data class LocalEditorState(
  val clipTitle: String = "Shinjuku_Neon_Cut.mp4",
  val sourceDescription: String = "Sample Studio Clip • 1080p • 60fps",
  val pickedVideoUri: String? = null,
  @DrawableRes val previewRes: Int = R.drawable.img_preview_cyber_city_1797077794857,
  val totalDurationSeconds: Int = 60,
  val trimStartSeconds: Float = 8f,
  val trimEndSeconds: Float = 38f,
  val playheadSeconds: Float = 8f,
  val isPlaying: Boolean = false,
  val aspectRatio: AspectRatioOption = AspectRatioOption.ORIGINAL,
  val cropZoom: Float = 1.0f,
  val cropOffsetX: Float = 0f,
  val cropOffsetY: Float = 0f,
  val showRuleOfThirds: Boolean = true,
)

enum class ExportStage(val label: String) {
  IDLE("Ready to render"),
  PREPARING("Preparing timeline & frame buffers"),
  APPLYING_EDITS("Applying trim & crop geometry"),
  ENCODING("Encoding H.264 MP4 stream"),
  COMPLETED("Render preview complete"),
  CANCELLED("Export cancelled"),
}

data class ExportState(
  val fileName: String = "KLYRO_Shinjuku_Edit.mp4",
  val aspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT_9_16,
  val trimSummary: String = "00:08 → 00:38 (30s)",
  val cropSummary: String = "1.00x • Centered",
  val stage: ExportStage = ExportStage.IDLE,
  val progress: Float = 0f,
  val savedToMoviesFolder: Boolean = false,
  val targetPath: String = "Movies/KLYRO/KLYRO_Shinjuku_Edit.mp4",
  val shareTriggered: Boolean = false,
)

object SampleKlyroCatalog {
  val recentProjects =
    listOf(
      RecentProject(
        id = "proj_shinjuku",
        title = "Shinjuku Rain Cut",
        sourceLabel = "Local 4K Clip",
        durationSeconds = 30,
        resolution = "1080×1920",
        aspectRatio = AspectRatioOption.PORTRAIT_9_16,
        updatedAt = "12m ago",
        thumbnailRes = R.drawable.img_preview_cyber_city_1797077794857,
        fileSizeLabel = "42.6 MB",
      ),
      RecentProject(
        id = "proj_alpine",
        title = "Dolomites Twilight Drone",
        sourceLabel = "MP4 Stream",
        durationSeconds = 46,
        resolution = "3840×2160",
        aspectRatio = AspectRatioOption.LANDSCAPE_16_9,
        updatedAt = "2h ago",
        thumbnailRes = R.drawable.img_preview_alpine_drone_1797077793773,
        fileSizeLabel = "118.4 MB",
      ),
      RecentProject(
        id = "proj_studio",
        title = "Cinema Rig B-Roll",
        sourceLabel = "YouTube Download",
        durationSeconds = 18,
        resolution = "1080×1080",
        aspectRatio = AspectRatioOption.SQUARE_1_1,
        updatedAt = "Yesterday",
        thumbnailRes = R.drawable.img_preview_studio_desk_1797077794683,
        fileSizeLabel = "24.1 MB",
      ),
    )

  fun formatSeconds(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
  }

  fun parseTimestampToSeconds(raw: String): Int? {
    val tokens = raw.trim().split(":")
    if (tokens.isEmpty() || tokens.any { it.isBlank() || it.toLongOrNull() == null }) return null
    val parts = tokens.map { it.toLong() }
    val total = runCatching {
      when (parts.size) {
        1 -> parts[0].takeIf { it >= 0L }
        2 -> if (parts[0] >= 0L && parts[1] in 0L..59L) {
          Math.addExact(Math.multiplyExact(parts[0], 60L), parts[1])
        } else null
        3 -> if (parts[0] >= 0L && parts[1] in 0L..59L && parts[2] in 0L..59L) {
          Math.addExact(Math.addExact(Math.multiplyExact(parts[0], 3600L), Math.multiplyExact(parts[1], 60L)), parts[2])
        } else null
        else -> null
      }
    }.getOrNull() ?: return null
    return total.takeIf { it in 0L..Int.MAX_VALUE.toLong() }?.toInt()
  }
}
