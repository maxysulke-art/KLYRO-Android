package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Mp4ImporterState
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Mp4ImporterScreen(
  state: Mp4ImporterState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onStartImport: () -> Unit,
  onCancelImport: () -> Unit,
  onOpenInEditor: () -> Unit,
) {
  val animatedProgress by animateFloatAsState(targetValue = state.progress, label = "mp4_prog")
  val looksLikeMp4 = state.urlInput.trim().contains(".mp4", ignoreCase = true)

  Scaffold(
    containerColor = KlyroVoid,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "MP4 Importer",
        subtitle = "DIRECT URL INGEST",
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
        KlyroStudioCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Direct MP4 Stream",
              style = MaterialTheme.typography.titleMedium,
              color = KlyroTextPrimary,
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = if (looksLikeMp4) KlyroPurpleContainer else KlyroSurfaceElevated,
              border =
                BorderStroke(
                  1.dp,
                  if (looksLikeMp4) KlyroPurple.copy(alpha = 0.5f) else KlyroOutline,
                ),
            ) {
              Text(
                text = if (looksLikeMp4) "MP4 DETECTED" else "STREAM URL",
                style = MaterialTheme.typography.labelSmall,
                color = if (looksLikeMp4) KlyroPurpleSoft else KlyroTextSecondary,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          KlyroTextField(
            value = state.urlInput,
            onValueChange = onUrlChange,
            label = "Direct MP4 URL",
            placeholder = "https://cdn.example.com/clip.mp4",
            leadingIcon = Icons.Rounded.Link,
            isMonospace = true,
            trailingContent = {
              if (state.urlInput.isNotEmpty()) {
                IconButton(onClick = { onUrlChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Clear URL",
                    tint = KlyroTextMuted,
                  )
                }
              }
            },
            modifier = Modifier.testTag("mp4_url_input"),
          )

          Spacer(modifier = Modifier.height(10.dp))

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SampleUrlChip(
              label = "Alpine 1080p .mp4",
              onClick = { onUrlChange("https://cdn.klyro.studio/samples/alpine_twilight_1080p.mp4") },
            )
            SampleUrlChip(
              label = "Shinjuku 4K .mp4",
              onClick = { onUrlChange("https://cdn.klyro.studio/samples/shinjuku_rain_4k.mp4") },
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          KlyroPrimaryButton(
            text =
              when (state.status) {
                TaskProgressStatus.RUNNING -> "Importing Stream…"
                TaskProgressStatus.COMPLETED -> "Re-Import Preview"
                else -> "Import MP4"
              },
            icon = Icons.Rounded.CloudDownload,
            enabled = state.urlInput.isNotBlank() && state.status != TaskProgressStatus.RUNNING,
            onClick = onStartImport,
            modifier = Modifier.testTag("mp4_import_button"),
          )
        }

        // Download Progress Indicator Card
        KlyroStudioCard(
          highlighted = state.status == TaskProgressStatus.RUNNING || state.status == TaskProgressStatus.COMPLETED,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(52.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(
                progress = { if (state.status == TaskProgressStatus.IDLE) 0f else animatedProgress },
                color =
                  when (state.status) {
                    TaskProgressStatus.COMPLETED -> KlyroMint
                    TaskProgressStatus.CANCELLED -> KlyroCoral
                    else -> KlyroPurple
                  },
                trackColor = KlyroSurfaceHighest,
                strokeWidth = 4.dp,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxSize(),
              )
              if (state.status == TaskProgressStatus.COMPLETED) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Import complete",
                  tint = KlyroMint,
                  modifier = Modifier.size(22.dp),
                )
              } else {
                Text(
                  text = "${(animatedProgress * 100).toInt()}%",
                  fontFamily = KlyroMonoFontFamily,
                  style = MaterialTheme.typography.labelMedium,
                  color = KlyroTextPrimary,
                )
              }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  when (state.status) {
                    TaskProgressStatus.IDLE -> "Idle • Ready to import"
                    TaskProgressStatus.RUNNING -> "Downloading MP4 Stream"
                    TaskProgressStatus.COMPLETED -> "Preview Stream Imported"
                    TaskProgressStatus.CANCELLED -> "Import Cancelled"
                    TaskProgressStatus.FAILED -> "Import Failed"
                  },
                style = MaterialTheme.typography.titleMedium,
                color = KlyroTextPrimary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = KlyroTextSecondary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${state.downloadedMb} / ${state.totalMb}",
                fontFamily = KlyroMonoFontFamily,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.labelMedium,
                color = KlyroPurpleSoft,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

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
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
          )

          if (state.status == TaskProgressStatus.RUNNING) {
            Spacer(modifier = Modifier.height(12.dp))
            KlyroSecondaryButton(
              text = "Cancel Import",
              icon = Icons.Rounded.Close,
              isDestructive = true,
              onClick = onCancelImport,
              modifier = Modifier.fillMaxWidth().testTag("mp4_cancel_button"),
            )
          }

          AnimatedVisibility(visible = state.status == TaskProgressStatus.COMPLETED) {
            Column(
              modifier = Modifier.padding(top = 14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp)),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_preview_alpine_drone_1797077793773),
                  contentDescription = "Imported MP4 preview frame",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }

              KlyroSecondaryButton(
                text = "Open in Local Video Editor",
                icon = Icons.Rounded.ContentCut,
                onClick = onOpenInEditor,
                modifier = Modifier.fillMaxWidth().testTag("mp4_open_editor_button"),
              )
            }
          }
        }

        PrototypeNoticeBanner(
          text = "MP4 Importer previews download progress UI only. Live HTTP streaming requires native OkHttp / DownloadManager integration.",
        )
      }
    }
  }
}

@Composable
private fun SampleUrlChip(label: String, onClick: () -> Unit) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = KlyroSurfaceElevated,
    border = BorderStroke(1.dp, KlyroOutline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = KlyroTextSecondary,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
  }
}
