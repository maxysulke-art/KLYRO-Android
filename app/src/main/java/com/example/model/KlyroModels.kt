package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

data class MaglevQuality(
  val height: Int,
  val sizeLabel: String,
  val detail: String,
)

enum class ExportResolution(val label: String, val shortSide: Int, val detail: String) {
  SD_480("480p", 480, "Smaller file"),
  HD_720("720p", 720, "HD"),
  FHD_1080("1080p", 1080, "Full HD"),
  QHD_1440("1440p", 1440, "2K"),
  UHD_2160("2160p", 2160, "4K"),
}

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

data class MaglevDownloaderState(
  val urlInput: String = "",
  val availableQualities: List<MaglevQuality> = emptyList(),
  val selectedQualityHeight: Int? = 1080,
  val audioOnlyAvailable: Boolean = false,
  val isResolvingFormats: Boolean = false,
  val resolvedTitle: String = "",
  val status: TaskProgressStatus = TaskProgressStatus.IDLE,
  val progress: Float = 0f,
  val speedLabel: String = "0.0 MB/s",
  val etaLabel: String = "--",
  val downloadedLabel: String = "0 MB",
  val isClipProcessing: Boolean = false,
  val isSavingToDevice: Boolean = false,
  val savedToDevice: Boolean = false,
  val statusMessage: String = "Paste a video URL, then check its available qualities.",
)

data class Mp4ImporterState(
  val urlInput: String = "",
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
  val exportResolution: ExportResolution = ExportResolution.FHD_1080,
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
  val resolutionSummary: String = "1080p",
  val stage: ExportStage = ExportStage.IDLE,
  val progress: Float = 0f,
  val savedToMoviesFolder: Boolean = false,
  val targetPath: String = "Movies/KLYRO/KLYRO_Shinjuku_Edit.mp4",
  val shareTriggered: Boolean = false,
  val exportedFilePath: String? = null,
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
        sourceLabel = "Maglev Clip",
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
    val parts = raw.trim().split(":").mapNotNull { it.toIntOrNull() }
    return when (parts.size) {
      1 -> parts[0].takeIf { it >= 0 }
      2 -> if (parts[0] >= 0 && parts[1] in 0..59) parts[0] * 60 + parts[1] else null
      3 ->
        if (parts[0] >= 0 && parts[1] in 0..59 && parts[2] in 0..59) {
          parts[0] * 3600 + parts[1] * 60 + parts[2]
        } else {
          null
        }
      else -> null
    }
  }
}
