package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DownloaderState
import com.example.model.TaskProgressStatus
import com.example.model.DownloadFormat
import com.example.ui.components.@@PRIMARY@@
import com.example.ui.components.KlyroButton
import com.example.ui.components.@@SECONDARY@@
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroTextField
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.MaterialTheme.colorScheme.error
import com.example.ui.theme.MaterialTheme.colorScheme.tertiary
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.primaryContainer
import com.example.ui.theme.MaterialTheme.colorScheme.primarySoft
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceElevated
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceHighest
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.background

@Composable
fun DownloaderScreen(
  state: DownloaderState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onSelectFormat: (DownloadFormat) -> Unit,
  onLoadInfo: () -> Unit,
  onStartChange: (String) -> Unit,
  onEndChange: (String) -> Unit,
  onStartDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onOpenInEditor: () -> Unit,
) {
  val animatedProgress by animateFloatAsState(targetValue = state.progress, label = "downloader_prog")

  Scaffold(
    containerColor = com.example.ui.theme.LocalKlyroThemeSpec.current.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "YouTube Downloader",
        subtitle = "YT-DLP + FFMPEG",
        onBack = onBack,
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Source URL Input
        KlyroCard {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier =
                  Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primarySoft,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Media Source URL",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Surface(
              onClick = { onUrlChange("https://www.youtube.com/watch?v=aqz-KE-bpKQ") },
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceElevated,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(
                text = "Sample URL",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primarySoft,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          KlyroTextField(
            value = state.urlInput,
            onValueChange = onUrlChange,
            label = "Video or Clip URL",
            placeholder = "https://youtu.be/...",
            leadingIcon = Icons.Rounded.Link,
            isMonospace = true,
            trailingContent = {
              if (state.urlInput.isNotEmpty()) {
                IconButton(onClick = { onUrlChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Clear URL",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            },
            modifier = Modifier.testTag("downloader_url_input"),
          )
        }

        if (state.title.isNotBlank() || state.isLoadingInfo || state.errorMessage != null) {
          KlyroCard {
            Text(
              text = state.title.ifBlank { if (state.isLoadingInfo) "Extracting video information…" else "Video information" },
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (state.durationLabel.isNotBlank()) {
              Text(text = "Duration • ${state.durationLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state.errorMessage != null) {
              Text(text = state.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
          }
        }
        KlyroButton(
          outlined = true,
          text = if (state.isLoadingInfo) "Extracting formats…" else "Get real video formats",
          icon = Icons.Rounded.HighQuality,
          onClick = onLoadInfo,
          enabled = !state.isLoadingInfo && state.status != TaskProgressStatus.RUNNING && state.urlInput.isNotBlank(),
          modifier = Modifier.fillMaxWidth().testTag("downloader_fetch_formats_button"),
        )

        // Video Quality Selection
        KlyroCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.HighQuality,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primarySoft,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Video Quality",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = state.selectedFormat?.bitrateLabel ?: "—",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primarySoft,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.formats.isEmpty()) {
              Text(
                text = "Fetch formats to see the qualities actually available for this video.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            state.formats.forEach { quality ->
              val selected = state.selectedFormat == quality
              Surface(
                shape = RoundedCornerShape(14.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                border =
                  BorderStroke(
                    width = 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                  ),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = state.status != TaskProgressStatus.RUNNING) {
                      onSelectFormat(quality)
                    }
                    .testTag("downloader_quality_${quality.id}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  RadioButton(
                    selected = selected,
                    onClick = {
                      if (state.status != TaskProgressStatus.RUNNING) onSelectFormat(quality)
                    },
                    colors =
                      RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      ),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = quality.label,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = quality.spec,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceElevated,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  ) {
                    Text(
                      text = quality.estimatedSize,
                      fontFamily = KlyroMonoFontFamily,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) MaterialTheme.colorScheme.primarySoft else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(text = "Clip range (optional)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
          Text(text = "Leave both empty to download the full video.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KlyroTextField(
              value = state.startTimestamp, onValueChange = onStartChange,
              label = "Start time", placeholder = "MM:SS or HH:MM:SS",
              leadingIcon = Icons.Rounded.ContentCut, isMonospace = true,
              modifier = Modifier.weight(1f).testTag("downloader_start_input"),
            )
            KlyroTextField(
              value = state.endTimestamp, onValueChange = onEndChange,
              label = "End time", placeholder = "MM:SS or HH:MM:SS",
              leadingIcon = Icons.Rounded.ContentCut, isMonospace = true,
              modifier = Modifier.weight(1f).testTag("downloader_end_input"),
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
          KlyroButton(
            text =
              when (state.status) {
                TaskProgressStatus.RUNNING -> "Downloading…"
                TaskProgressStatus.COMPLETED -> "Download Again"
                else -> "Download (${state.selectedFormat?.label ?: "Select format"})"
              },
            icon = Icons.Rounded.Download,
            enabled = state.urlInput.isNotBlank() && state.selectedFormat != null && state.status != TaskProgressStatus.RUNNING,
            onClick = onStartDownload,
            modifier = Modifier.testTag("downloader_download_button"),
          )
        }

        // Download Progress & Cancellation UI
        AnimatedVisibility(visible = state.status != TaskProgressStatus.IDLE) {
          KlyroCard(
            ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.status == TaskProgressStatus.COMPLETED) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Complete",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                  text =
                    when (state.status) {
                      TaskProgressStatus.RUNNING -> "Downloading"
                      TaskProgressStatus.COMPLETED -> "Download Complete"
                      TaskProgressStatus.CANCELLED -> "Download Cancelled"
                      TaskProgressStatus.FAILED -> "Download Failed"
                      TaskProgressStatus.IDLE -> ""
                    },
                  style = MaterialTheme.typography.titleMedium,
                  color =
                    when (state.status) {
                      TaskProgressStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
                      TaskProgressStatus.CANCELLED, TaskProgressStatus.FAILED -> MaterialTheme.colorScheme.error
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                )
              }

              Text(
                text = "${(animatedProgress * 100).toInt()}%",
                fontFamily = KlyroMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primarySoft,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
              progress = { animatedProgress },
              color =
                when (state.status) {
                  TaskProgressStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
                  TaskProgressStatus.CANCELLED, TaskProgressStatus.FAILED -> MaterialTheme.colorScheme.error
                  else -> MaterialTheme.colorScheme.primary
                },
              trackColor = MaterialTheme.colorScheme.surfaceHighest,
              strokeCap = StrokeCap.Round,
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${state.downloadedLabel} • ${state.speedLabel}",
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "ETA ${state.etaLabel}",
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = state.statusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (state.status) {
              TaskProgressStatus.RUNNING -> {
                KlyroButton(
                  outlined = true,
                  text = "Cancel Download",
                  icon = Icons.Rounded.Close,
                  onClick = onCancelDownload,
                  modifier = Modifier.fillMaxWidth().testTag("downloader_cancel_button"),
                )
              }
              TaskProgressStatus.COMPLETED -> {
                if (state.selectedFormat?.isAudioOnly == true) {
                  Text(
                    text = "Audio saved to Downloads/KLYRO.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  KlyroButton(
                    outlined = true,
                    text = "Open in Local Video Editor",
                    icon = Icons.Rounded.ContentCut,
                    onClick = onOpenInEditor,
                    modifier = Modifier.fillMaxWidth().testTag("downloader_open_editor_button"),
                  )
                }
              }
              else -> Unit
            }
          }
        }

      }
    }
  }
}
