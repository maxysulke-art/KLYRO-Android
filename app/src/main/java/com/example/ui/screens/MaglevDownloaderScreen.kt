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
import com.example.model.MaglevDownloaderState
import com.example.model.TaskProgressStatus
import com.example.ui.components.KlyroPrimaryButton
import com.example.ui.components.KlyroSecondaryButton
import com.example.ui.components.KlyroStudioCard
import com.example.ui.components.KlyroTextField
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.theme.KlyroCoral
import com.example.ui.theme.KlyroMint
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.KlyroOutline
import com.example.ui.theme.KlyroPurple
import com.example.ui.theme.KlyroPurpleContainer
import com.example.ui.theme.KlyroPurpleSoft
import com.example.ui.theme.KlyroSurfaceElevated
import com.example.ui.theme.KlyroSurfaceHighest
import com.example.ui.theme.KlyroTextMuted
import com.example.ui.theme.KlyroTextPrimary
import com.example.ui.theme.KlyroTextSecondary
import com.example.ui.theme.KlyroVoid

@Composable
fun MaglevDownloaderScreen(
  state: MaglevDownloaderState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onFetchFormats: () -> Unit,
  onSelectQuality: (Int?) -> Unit,
  onStartDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onOpenInEditor: () -> Unit,
  onExportToDevice: () -> Unit,
) {
  val animatedProgress by animateFloatAsState(targetValue = state.progress, label = "maglev_prog")

  Scaffold(
    containerColor = KlyroVoid,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "Maglev Downloader",
        subtitle = "STREAM EXTRACTION UI",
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
        KlyroStudioCard {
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
                    .background(KlyroPurpleContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  tint = KlyroPurpleSoft,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Media Source URL",
                style = MaterialTheme.typography.titleMedium,
                color = KlyroTextPrimary,
              )
            }

            Surface(
              onClick = { onUrlChange("https://youtu.be/klyro_demo_reel?t=18&end=54") },
              enabled = state.status != TaskProgressStatus.RUNNING && !state.isResolvingFormats,
              shape = RoundedCornerShape(50),
              color = KlyroSurfaceElevated,
              border = BorderStroke(1.dp, KlyroOutline),
            ) {
              Text(
                text = "Sample URL",
                style = MaterialTheme.typography.labelMedium,
                color = KlyroPurpleSoft,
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
            enabled = state.status != TaskProgressStatus.RUNNING && !state.isResolvingFormats,
            trailingContent = {
              if (state.urlInput.isNotEmpty()) {
                IconButton(
                  enabled = state.status != TaskProgressStatus.RUNNING && !state.isResolvingFormats,
                  onClick = { onUrlChange("") },
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Clear URL",
                    tint = KlyroTextMuted,
                  )
                }
              }
            },
            modifier = Modifier.testTag("maglev_url_input"),
          )
        }

        // Resolve the real formats first; never advertise qualities the source does not contain.
        KlyroStudioCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = KlyroPurpleSoft, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Available quality", style = MaterialTheme.typography.titleMedium, color = KlyroTextPrimary)
            }
            if (state.resolvedTitle.isNotBlank()) {
              Text(state.resolvedTitle, style = MaterialTheme.typography.labelSmall, color = KlyroTextSecondary, maxLines = 1)
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            if (state.isClipProcessing) "Maglev has finished downloading the source. KLYRO is now extracting your selected timestamps." else state.clipRangeLabel?.let { "Planned clip: $it. Maglev downloads the source, then extracts this range." } ?: "KLYRO checks the source first and only shows formats it can actually download.",
            style = MaterialTheme.typography.bodySmall,
            color = KlyroTextSecondary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          KlyroSecondaryButton(
            text = if (state.isResolvingFormats) "Checking source…" else "Check available qualities",
            icon = Icons.Rounded.HighQuality,
            onClick = onFetchFormats,
            modifier = Modifier.fillMaxWidth().testTag("maglev_check_formats_button"),
          )
          if (state.availableQualities.isNotEmpty() || state.audioOnlyAvailable) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              state.availableQualities.forEach { quality ->
                val selected = state.selectedQualityHeight == quality.height
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = if (selected) KlyroPurpleContainer.copy(alpha = 0.55f) else KlyroVoid.copy(alpha = 0.5f),
                  border = BorderStroke(1.dp, if (selected) KlyroPurple else KlyroOutline),
                  modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = state.status != TaskProgressStatus.RUNNING && !state.isResolvingFormats) {
                      onSelectQuality(quality.height)
                    }.testTag("maglev_quality_${quality.height}p"),
                ) {
                  Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                      selected = selected,
                      onClick = { if (state.status != TaskProgressStatus.RUNNING) onSelectQuality(quality.height) },
                      colors = RadioButtonDefaults.colors(selectedColor = KlyroPurple, unselectedColor = KlyroTextMuted),
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                      Text("${quality.height}p", style = MaterialTheme.typography.titleMedium, color = KlyroTextPrimary)
                      Text(quality.detail, style = MaterialTheme.typography.bodySmall, color = KlyroTextSecondary)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = KlyroSurfaceElevated, border = BorderStroke(1.dp, KlyroOutline)) {
                      Text(quality.sizeLabel, fontFamily = KlyroMonoFontFamily, style = MaterialTheme.typography.labelMedium,
                        color = if (selected) KlyroPurpleSoft else KlyroTextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                  }
                }
              }
              if (state.audioOnlyAvailable && state.clipRangeLabel == null) {
                val selected = state.selectedQualityHeight == null
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = if (selected) KlyroPurpleContainer.copy(alpha = 0.55f) else KlyroVoid.copy(alpha = 0.5f),
                  border = BorderStroke(1.dp, if (selected) KlyroPurple else KlyroOutline),
                  modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = state.status != TaskProgressStatus.RUNNING) { onSelectQuality(null) }
                    .testTag("maglev_quality_audio"),
                ) {
                  Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected, onClick = { onSelectQuality(null) })
                    Spacer(Modifier.width(6.dp))
                    Column {
                      Text("Audio only", style = MaterialTheme.typography.titleMedium, color = KlyroTextPrimary)
                      Text("Audio format supplied by source", style = MaterialTheme.typography.bodySmall, color = KlyroTextSecondary)
                    }
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(16.dp))
            KlyroPrimaryButton(
              text = when (state.status) {
                TaskProgressStatus.RUNNING -> "Downloading…"
                TaskProgressStatus.COMPLETED -> "Download Again"
                else -> if (state.selectedQualityHeight == null) "Download audio" else "Download ${state.selectedQualityHeight}p"
              },
              icon = Icons.Rounded.Download,
              enabled = state.urlInput.isNotBlank() && state.status != TaskProgressStatus.RUNNING && !state.isResolvingFormats,
              onClick = onStartDownload,
              modifier = Modifier.testTag("maglev_download_button"),
            )
          }
        }

        // Download Progress & Cancellation UI
        AnimatedVisibility(visible = state.status != TaskProgressStatus.IDLE) {
          KlyroStudioCard(
            highlighted = state.status == TaskProgressStatus.RUNNING || state.status == TaskProgressStatus.COMPLETED,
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
                    tint = KlyroMint,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                  text =
                    when (state.status) {
                      TaskProgressStatus.RUNNING -> if (state.isClipProcessing) "Extracting Selected Clip" else "Downloading Video"
                      TaskProgressStatus.COMPLETED -> "Download Complete"
                      TaskProgressStatus.CANCELLED -> "Transfer Cancelled"
                      TaskProgressStatus.IDLE -> ""
                    },
                  style = MaterialTheme.typography.titleMedium,
                  color =
                    when (state.status) {
                      TaskProgressStatus.COMPLETED -> KlyroMint
                      TaskProgressStatus.CANCELLED -> KlyroCoral
                      else -> KlyroTextPrimary
                    },
                )
              }

              Text(
                text = "${(animatedProgress * 100).toInt()}%",
                fontFamily = KlyroMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = KlyroPurpleSoft,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
              progress = { animatedProgress },
              color =
                when (state.status) {
                  TaskProgressStatus.COMPLETED -> KlyroMint
                  TaskProgressStatus.CANCELLED -> KlyroCoral
                  else -> KlyroPurple
                },
              trackColor = KlyroSurfaceHighest,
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
                color = KlyroTextSecondary,
              )
              Text(
                text = "ETA ${state.etaLabel}",
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = KlyroTextSecondary,
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = state.statusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = KlyroTextMuted,
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (state.status) {
              TaskProgressStatus.RUNNING -> {
                KlyroSecondaryButton(
                  text = "Cancel Download",
                  icon = Icons.Rounded.Close,
                  isDestructive = true,
                  onClick = onCancelDownload,
                  modifier = Modifier.fillMaxWidth().testTag("maglev_cancel_button"),
                )
              }
              TaskProgressStatus.COMPLETED -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  KlyroPrimaryButton(
                    text = "Open in Local Video Editor",
                    icon = Icons.Rounded.ContentCut,
                    onClick = onOpenInEditor,
                    modifier = Modifier.fillMaxWidth().testTag("maglev_open_editor_button"),
                  )
                  KlyroSecondaryButton(
                    text = when {
                      state.savedToDevice -> "Saved to Device"
                      state.isSavingToDevice -> "Saving to Device…"
                      else -> "Export Video to Device"
                    },
                    icon = Icons.Rounded.Download,
                    onClick = onExportToDevice,
                    enabled = !state.isSavingToDevice && !state.savedToDevice && state.selectedQualityHeight != null,
                    modifier = Modifier.fillMaxWidth().testTag("maglev_export_to_device_button"),
                  )
                }
              }
              else -> Unit
            }
          }
        }

        PrototypeNoticeBanner(
          text = "Maglev uses the native downloader for supported video pages. Site compatibility and native-core availability may vary.",
        )
      }
    }
  }
}
