package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DownloadFormat
import com.example.model.DownloaderState
import com.example.model.SampleKlyroCatalog
import com.example.model.TaskProgressStatus
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroPillInput
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.LocalKlyroThemeSpec
import java.net.HttpURLConnection
import java.net.URL

private val OrionMint = Color(0xFF7CE3A0)
private val OrionInk = Color(0xFF07130C)
private val OrionPill = Color(0xFF141820)
private val OrionMuted = Color(0xFF9AA4B2)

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
  val spec = LocalKlyroThemeSpec.current
  val animatedProgress by animateFloatAsState(state.progress, label = "downloader_progress")
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val thumbnail by androidx.compose.runtime.produceState<Bitmap?>(null, state.thumbnailUrl) {
    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      try {
        val imageUrl = state.thumbnailUrl ?: return@withContext null
        val connection = URL(imageUrl).openConnection() as HttpURLConnection
        try {
          connection.connectTimeout = 350
          connection.readTimeout = 350
          BitmapFactory.decodeStream(connection.inputStream)
        } finally {
          connection.disconnect()
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        null
      }
    }
  }

  Scaffold(
    containerColor = spec.background,
    topBar = { KlyroTopBar("Downloader", "YOUTUBE VIDEO", onBack = onBack) },
  ) { padding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
        .padding(bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      KlyroCard {
        Text("Video link", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          KlyroPillInput(
            value = state.urlInput,
            onValueChange = onUrlChange,
            placeholder = "Paste YouTube link...",
            leadingIcon = Icons.Rounded.Link,
            modifier = Modifier.weight(1f).testTag("downloader_url_input"),
          )
          TextButtonPill("Paste") {
            clipboard.getText()?.text?.trim()?.takeIf(String::isNotBlank)?.let(onUrlChange)
          }
          IconButton(onClick = { onUrlChange("") }, enabled = state.urlInput.isNotBlank()) {
            Icon(Icons.Rounded.Close, contentDescription = "Clear URL", tint = OrionMuted)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DownloaderActionPill(
            text = if (state.status == TaskProgressStatus.RUNNING) "Downloading…" else "Download",
            icon = Icons.Rounded.Download,
            enabled = state.urlInput.isNotBlank() && state.status != TaskProgressStatus.RUNNING,
            mint = true,
            modifier = Modifier.weight(1f).testTag("downloader_download_button"),
            onClick = onStartDownload,
          )
          DownloaderActionPill(
            text = if (state.isLoadingInfo) "Fetching…" else "Fetch",
            icon = Icons.Rounded.HighQuality,
            enabled = state.urlInput.isNotBlank() && !state.isLoadingInfo && state.status != TaskProgressStatus.RUNNING,
            mint = false,
            modifier = Modifier.weight(1f).testTag("downloader_fetch_formats_button"),
            onClick = onLoadInfo,
          )
        }
        if (state.errorMessage != null) {
          Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }

      if (thumbnail != null || state.title.isNotBlank() || state.previewChannel.isNotBlank() ||
        state.isLoadingInfo || state.status == TaskProgressStatus.RUNNING) {
        KlyroCard {
          thumbnail?.let { bitmap ->
            Image(
              bitmap.asImageBitmap(),
              contentDescription = "Video thumbnail",
              modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)),
              contentScale = ContentScale.Crop,
            )
          }
          Text(
            state.title.ifBlank { if (state.isLoadingInfo) "Checking video formats…" else "YouTube video preview" },
            style = MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
          )
          if (state.previewChannel.isNotBlank()) {
            Text(state.previewChannel, style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
          }
          if (state.durationLabel.isNotBlank()) {
            Text(state.durationLabel, style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = spec.elevatedSurface,
        contentColor = spec.textPrimary,
        border = BorderStroke(1.dp, OrionMint.copy(alpha = .58f)),
        shadowElevation = 7.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = OrionMint)
            Column(Modifier.weight(1f)) {
              Text("Video Quality", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Choose a resolution and see its estimated size", style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
            }
          }
          if (state.formats.isEmpty()) {
            Text(
              "Default download is capped at 720p. Fetch qualities to view available resolutions and estimated sizes.",
              style = MaterialTheme.typography.bodyMedium,
              color = spec.textSecondary,
            )
          } else {
            state.formats.forEach { format ->
              val selected = state.selectedFormat == format
              val title = when {
                format.isAudioOnly -> "M4A Audio"
                format.label.startsWith("1080p") -> "1080p FHD"
                format.label.startsWith("720p") -> "720p HD"
                format.label.startsWith("480p") -> "480p SD"
                format.label.startsWith("360p") -> "360p"
                else -> format.label
              }
              Surface(
                onClick = { onSelectFormat(format) },
                enabled = state.status != TaskProgressStatus.RUNNING,
                shape = RoundedCornerShape(16.dp),
                color = if (selected) OrionMint else OrionPill,
                contentColor = if (selected) OrionInk else spec.textPrimary,
                border = BorderStroke(
                  if (selected) 1.8.dp else 1.dp,
                  if (selected) OrionMint else Color(0xFF303946),
                ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (selected) OrionInk else spec.textPrimary)
                    Text("Estimated size • ${format.estimatedSize}", style = MaterialTheme.typography.bodySmall, color = if (selected) OrionInk.copy(alpha = .78f) else OrionMuted)
                  }
                  if (selected) {
                    Text("SELECTED", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = OrionInk)
                  }
                }
              }
            }
          }
        }
      }

      KlyroCard {
        Text("Clip range", style = MaterialTheme.typography.titleMedium)
        Text("Leave both empty to download the full video.", style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TimestampPillInput(
            value = state.startTimestamp,
            onValueChange = onStartChange,
            placeholder = "Start 00:00",
            modifier = Modifier.weight(1f).testTag("downloader_start_input"),
          )
          TimestampPillInput(
            value = state.endTimestamp,
            onValueChange = onEndChange,
            placeholder = "End 00:15",
            modifier = Modifier.weight(1f).testTag("downloader_end_input"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
          listOf(5, 10, 15, 30).forEach { seconds ->
            Surface(
              onClick = {
                val start = SampleKlyroCatalog.parseTimestampToSeconds(state.startTimestamp) ?: 0
                onEndChange(SampleKlyroCatalog.formatSeconds(start + seconds))
                if (state.startTimestamp.isBlank()) onStartChange("00:00")
              },
              shape = CircleShape,
              color = OrionPill,
              border = BorderStroke(1.dp, Color(0xFF303946)),
              modifier = Modifier.weight(1f).height(38.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text("+${seconds}s", color = OrionMuted, fontWeight = FontWeight.SemiBold, maxLines = 1)
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = state.status != TaskProgressStatus.IDLE) {
        KlyroCard {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
              if (state.status == TaskProgressStatus.COMPLETED) Icon(Icons.Rounded.CheckCircle, contentDescription = "Complete", tint = spec.accent)
              Text(
                when (state.status) {
                  TaskProgressStatus.RUNNING -> "Downloading"
                  TaskProgressStatus.COMPLETED -> "Download complete"
                  TaskProgressStatus.CANCELLED -> "Download cancelled"
                  TaskProgressStatus.FAILED -> "Download failed"
                  TaskProgressStatus.IDLE -> ""
                },
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Text("${(animatedProgress * 100).toInt()}%", fontFamily = KlyroMonoFontFamily, fontWeight = FontWeight.Bold, color = spec.accent)
          }
          LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = spec.accent,
            trackColor = spec.elevatedSurface,
          )
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(state.speedLabel, style = MaterialTheme.typography.labelMedium, fontFamily = KlyroMonoFontFamily)
            Text("ETA ${state.etaLabel}", style = MaterialTheme.typography.labelMedium, fontFamily = KlyroMonoFontFamily)
          }
          Text(state.downloadedLabel, style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
          Text(state.statusMessage, style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
          when (state.status) {
            TaskProgressStatus.RUNNING -> DownloaderActionPill(
              text = "Cancel",
              icon = Icons.Rounded.Close,
              enabled = true,
              mint = false,
              modifier = Modifier.fillMaxWidth().testTag("downloader_cancel_button"),
              onClick = onCancelDownload,
            )
            TaskProgressStatus.COMPLETED -> {
              if (state.selectedFormat?.isAudioOnly != true) {
                DownloaderActionPill(
                  text = "Open in Editor",
                  icon = Icons.Rounded.ContentCut,
                  enabled = true,
                  mint = false,
                  modifier = Modifier.fillMaxWidth().testTag("downloader_open_editor_button"),
                  onClick = onOpenInEditor,
                )
              }
              DownloaderActionPill(
                text = "Share",
                icon = Icons.Rounded.Share,
                enabled = state.downloadedUri != null,
                mint = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                  state.downloadedUri?.let { raw ->
                    val send = Intent(Intent.ACTION_SEND).apply {
                      type = if (state.selectedFormat?.isAudioOnly == true) "audio/mp4" else "video/mp4"
                      putExtra(Intent.EXTRA_STREAM, Uri.parse(raw))
                      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Share with")) }
                  }
                },
              )
            }
            else -> Unit
          }
        }
      }
    }
  }
}

@Composable
private fun DownloaderActionPill(
  text: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  enabled: Boolean,
  mint: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val background = when {
    mint && enabled -> OrionMint
    mint -> Color(0xFF3A4540)
    else -> Color(0xFF29323A)
  }
  val foreground = when {
    mint && enabled -> OrionInk
    mint -> Color(0xFFB6C2BA)
    else -> Color(0xFFF0F3F6)
  }
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = background,
    contentColor = foreground,
    modifier = modifier.height(48.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 7.dp))
      Text(text, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
  }
}

@Composable
private fun TimestampPillInput(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = CircleShape,
    color = OrionPill,
    border = BorderStroke(1.dp, Color(0xFF303946)),
    modifier = modifier.height(46.dp),
  ) {
    Box(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (value.isEmpty()) {
        Text(placeholder, color = OrionMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
      }
      BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFE8EDF3)),
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun TextButtonPill(label: String, onClick: () -> Unit) {
  Surface(shape = CircleShape, color = OrionPill, onClick = onClick) {
    Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), color = OrionMuted, fontWeight = FontWeight.SemiBold)
  }
}
