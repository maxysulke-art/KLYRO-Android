package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import java.io.File
import androidx.core.content.FileProvider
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
import com.example.ui.components.KlyroPrimaryButton
import com.example.ui.components.KlyroSecondaryButton
import com.example.ui.components.KlyroStudioCard
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.theme.KlyroCoral
import com.example.ui.theme.KlyroMint
import com.example.ui.theme.KlyroMintContainer
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.KlyroOutline
import com.example.ui.theme.KlyroPurple
import com.example.ui.theme.KlyroPurpleContainer
import com.example.ui.theme.KlyroPurpleSoft
import com.example.ui.theme.KlyroSurfaceHighest
import com.example.ui.theme.KlyroTextMuted
import com.example.ui.theme.KlyroTextPrimary
import com.example.ui.theme.KlyroTextSecondary
import com.example.ui.theme.KlyroVoid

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
  val shareUri = state.exportedFilePath?.let { path ->
    runCatching {
      FileProvider.getUriForFile(context, context.packageName + ".fileprovider", File(path))
    }.getOrNull()
  }
  val animatedProgress by animateFloatAsState(targetValue = state.progress, label = "export_prog")
  val isRunning =
    state.stage == ExportStage.PREPARING ||
      state.stage == ExportStage.APPLYING_EDITS ||
      state.stage == ExportStage.ENCODING
  val isComplete = state.stage == ExportStage.COMPLETED

  Scaffold(
    containerColor = KlyroVoid,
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
        KlyroStudioCard(highlighted = isComplete || isRunning) {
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
                    ExportStage.COMPLETED -> KlyroMint
                    ExportStage.CANCELLED -> KlyroCoral
                    else -> KlyroPurple
                  },
                trackColor = KlyroSurfaceHighest,
                strokeWidth = 6.dp,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxSize(),
              )
              if (isComplete) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Export preview complete",
                  tint = KlyroMint,
                  modifier = Modifier.size(38.dp),
                )
              } else {
                Text(
                  text = "${(animatedProgress * 100).toInt()}%",
                  fontFamily = KlyroMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.titleLarge,
                  color = KlyroTextPrimary,
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = state.stage.label,
              style = MaterialTheme.typography.titleLarge,
              color =
                when (state.stage) {
                  ExportStage.COMPLETED -> KlyroMint
                  ExportStage.CANCELLED -> KlyroCoral
                  else -> KlyroTextPrimary
                },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = state.fileName,
              fontFamily = KlyroMonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = KlyroPurpleSoft,
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
              progress = { animatedProgress },
              color =
                when (state.stage) {
                  ExportStage.COMPLETED -> KlyroMint
                  ExportStage.CANCELLED -> KlyroCoral
                  else -> KlyroPurple
                },
              trackColor = KlyroSurfaceHighest,
              strokeCap = StrokeCap.Round,
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (isRunning) {
              KlyroSecondaryButton(
                text = "Cancel Export",
                icon = Icons.Rounded.Close,
                isDestructive = true,
                onClick = onCancelExport,
                modifier = Modifier.fillMaxWidth().testTag("export_cancel_button"),
              )
            } else if (state.stage == ExportStage.CANCELLED || state.stage == ExportStage.IDLE) {
              KlyroSecondaryButton(
                text = "Start Export Preview",
                icon = Icons.Rounded.Refresh,
                onClick = onRetryExport,
                modifier = Modifier.fillMaxWidth().testTag("export_retry_button"),
              )
            }
          }
        }

        // Render Spec Summary
        KlyroStudioCard {
          Text(
            text = "Render Specification",
            style = MaterialTheme.typography.titleMedium,
            color = KlyroTextPrimary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SpecRow("Aspect Ratio", state.aspectRatio.label)
          SpecRow("Trim Window", state.trimSummary)
          SpecRow("Crop Geometry", state.cropSummary)
          SpecRow("Output Resolution", state.resolutionSummary)
          SpecRow("Target Path", state.targetPath)
        }

        // Destination: Save to Movies/KLYRO & Share Video
        KlyroStudioCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(KlyroPurpleContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = KlyroPurpleSoft,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Save to Movies/KLYRO",
                style = MaterialTheme.typography.titleMedium,
                color = KlyroTextPrimary,
              )
              Text(
                text = state.targetPath,
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = KlyroTextSecondary,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (state.savedToMoviesFolder) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = KlyroMintContainer,
              border = BorderStroke(1.dp, KlyroMint.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Saved",
                  tint = KlyroMint,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Marked for Movies/KLYRO (Prototype Preview)",
                  style = MaterialTheme.typography.labelLarge,
                  color = KlyroMint,
                )
              }
            }
          } else {
            KlyroPrimaryButton(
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
            KlyroSecondaryButton(
              text = if (state.shareTriggered) "Share Opened" else "Share Video",
              icon = Icons.Rounded.Share,
              enabled = isComplete && shareUri != null,
              onClick = {
                val uri = shareUri
                if (uri != null) {
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, state.fileName)
                    clipData = ClipData.newUri(context.contentResolver, state.fileName, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                  runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Share KLYRO Video"))
                  }.onSuccess { onShareTriggered() }
                }
              },
              modifier = Modifier.weight(1f).testTag("share_video_button"),
            )
            KlyroSecondaryButton(
              text = "Home",
              icon = Icons.Rounded.Home,
              onClick = onBackHome,
              modifier = Modifier.weight(1f).testTag("export_home_button"),
            )
          }
        }

        PrototypeNoticeBanner(
          text = "Media3 renders an MP4 on your device. Save the completed clip to Movies/KLYRO using Android MediaStore.",
          modifier = Modifier.padding(bottom = 12.dp),
        )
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
      color = KlyroTextMuted,
    )
    Text(
      text = value,
      fontFamily = KlyroMonoFontFamily,
      style = MaterialTheme.typography.bodySmall,
      color = KlyroTextPrimary,
    )
  }
}
