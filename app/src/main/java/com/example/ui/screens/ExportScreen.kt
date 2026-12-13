package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ExportStage
import com.example.model.ExportState
import com.example.ui.components.@@PRIMARY@@
import com.example.ui.components.KlyroButton
import com.example.ui.components.@@SECONDARY@@
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.theme.MaterialTheme.colorScheme.error
import com.example.ui.theme.MaterialTheme.colorScheme.tertiary
import com.example.ui.theme.MaterialTheme.colorScheme.tertiaryContainer
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.primaryContainer
import com.example.ui.theme.MaterialTheme.colorScheme.primarySoft
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceHighest
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.background

@Composable
fun ExportScreen(
  state: ExportState,
  onBack: () -> Unit,
  onBackHome: () -> Unit,
  onRetryExport: () -> Unit,
  onCancelExport: () -> Unit,
  onSaveToMovies: () -> Unit,
  onShareTriggered: () -> Unit,
) {
  val context = LocalContext.current
  val animatedProgress by animateFloatAsState(targetValue = state.progress, label = "export_prog")
  val isRunning =
    state.stage == ExportStage.PREPARING ||
      state.stage == ExportStage.APPLYING_EDITS ||
      state.stage == ExportStage.ENCODING
  val isComplete = state.stage == ExportStage.COMPLETED

  Scaffold(
    containerColor = com.example.ui.theme.LocalKlyroThemeSpec.current.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "Export Video",
        subtitle = "RENDER & DESTINATION",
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
        // Export Progress Card
        KlyroCard() {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier = Modifier.size(96.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(
                progress = { animatedProgress },
                color =
                  when (state.stage) {
                    ExportStage.COMPLETED -> MaterialTheme.colorScheme.tertiary
                    ExportStage.CANCELLED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                  },
                trackColor = MaterialTheme.colorScheme.surfaceHighest,
                strokeWidth = 6.dp,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxSize(),
              )
              if (isComplete) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Export preview complete",
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(38.dp),
                )
              } else {
                Text(
                  text = "${(animatedProgress * 100).toInt()}%",
                  fontFamily = KlyroMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = state.stage.label,
              style = MaterialTheme.typography.titleLarge,
              color =
                when (state.stage) {
                  ExportStage.COMPLETED -> MaterialTheme.colorScheme.tertiary
                  ExportStage.CANCELLED -> MaterialTheme.colorScheme.error
                  else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = state.fileName,
              fontFamily = KlyroMonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primarySoft,
            )

            Spacer(modifier = Modifier.height(14.dp))

            com.example.ui.components.KlyroProgressBar(progress = animatedProgress, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(14.dp))

            if (isRunning) {
              KlyroButton(
                outlined = true,
                text = "Cancel Export",
                icon = Icons.Rounded.Close,
                onClick = onCancelExport,
                modifier = Modifier.fillMaxWidth().testTag("export_cancel_button"),
              )
            } else if (state.stage == ExportStage.CANCELLED || state.stage == ExportStage.IDLE) {
              KlyroButton(
                outlined = true,
                text = "Retry Export",
                icon = Icons.Rounded.Refresh,
                onClick = onRetryExport,
                modifier = Modifier.fillMaxWidth().testTag("export_retry_button"),
              )
            }
          }
        }

        // Render Spec Summary
        KlyroCard {
          Text(
            text = "Render Specification",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SpecRow("Aspect Ratio", state.aspectRatio.label)
          SpecRow("Trim Window", state.trimSummary)
          SpecRow("Crop Geometry", state.cropSummary)
          SpecRow("Target Path", state.targetPath)
        }

        // Destination: Save to Movies/KLYRO & Share Video
        KlyroCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primarySoft,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Save to Movies/KLYRO",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = state.targetPath,
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (state.savedToMoviesFolder) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Saved",
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Saved to Movies/KLYRO",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.tertiary,
                )
              }
            }
          } else {
            KlyroButton(
              text = "Save video to Movies/KLYRO",
              icon = Icons.Rounded.SaveAlt,
              enabled = isComplete,
              onClick = onSaveToMovies,
              modifier = Modifier.testTag("save_movies_klyro_button"),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            KlyroButton(
              outlined = true,
              text = if (state.shareTriggered) "Share Opened" else "Share Video",
              icon = Icons.Rounded.Share,
              enabled = isComplete,
              onClick = {
                onShareTriggered()
                val shareIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "KLYRO Video: ${state.fileName}")
                    val exportedUri = EditorExportOptions.lastExportUri?.let(Uri::parse)
                    if (exportedUri != null) {
                      type = "video/mp4"
                      putExtra(Intent.EXTRA_STREAM, exportedUri)
                      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } else {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, "Export unavailable: ${state.targetPath}")
                    }
                  }
                context.startActivity(Intent.createChooser(shareIntent, "Share KLYRO Video"))
              },
              modifier = Modifier.weight(1f).testTag("share_video_button"),
            )
            KlyroButton(
              outlined = true,
              text = "Home",
              icon = Icons.Rounded.Home,
              onClick = onBackHome,
              modifier = Modifier.weight(1f).testTag("export_home_button"),
            )
          }
        }

      }
    }
  }
}

@Composable
private fun SpecRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      fontFamily = KlyroMonoFontFamily,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
