package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.KlyroActionButton
import com.example.ui.components.KlyroButton
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroPillInput
import com.example.ui.components.KlyroTextField
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.LocalKlyroThemeSpec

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
  val thumbnail by androidx.compose.runtime.produceState<Bitmap?>(null, state.urlInput) {
    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      runCatching {
        val id = Regex("""(?:youtu\.be/|youtube\.com/(?:watch\?.*v=|shorts/|embed/))([A-Za-z0-9_-]{11})""")
          .find(state.urlInput)?.groupValues?.getOrNull(1)
        id?.let { BitmapFactory.decodeStream(java.net.URL("https://i.ytimg.com/vi/$it/hqdefault.jpg").openStream()) }
      }.getOrNull()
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Icon(Icons.Rounded.Close, contentDescription = "Clear URL")
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(Modifier.weight(1f)) {
            KlyroActionButton(
              text = if (state.status == TaskProgressStatus.RUNNING) "Downloading…" else "Download",
              icon = Icons.Rounded.Download,
              enabled = state.urlInput.isNotBlank() && !state.isLoadingInfo && state.status != TaskProgressStatus.RUNNING,
              onClick = onStartDownload,
              modifier = Modifier.testTag("downloader_download_button"),
            )
          }
          Box(Modifier.weight(1f)) {
            Button(
              onClick = onLoadInfo,
              enabled = state.urlInput.isNotBlank() && !state.isLoadingInfo && state.status != TaskProgressStatus.RUNNING,
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF29323A),
                contentColor = Color.White,
                disabledContainerColor = Color(0xFF343A40),
                disabledContentColor = Color(0xFFB8C0C7),
              ),
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("downloader_fetch_formats_button"),
            ) {
              Icon(Icons.Rounded.HighQuality, contentDescription = null)
              Text(
                if (state.isLoadingInfo) "Fetching…" else "Fetch",
                maxLines = 1,
                softWrap = false,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
        if (state.errorMessage != null) {
          Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }

      if (state.title.isNotBlank() || state.isLoadingInfo || state.status == TaskProgressStatus.RUNNING) {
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
            state.title.ifBlank { if (state.isLoadingInfo) "Fetching video details..." else "Downloading video..." },
            style = MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
          )
          if (state.durationLabel.isNotBlank()) {
            Text(state.durationLabel, style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
          }
        }
      }

      KlyroCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = spec.accent)
          Text("Video Quality", style = MaterialTheme.typography.titleMedium)
        }
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = state.selectedFormat == null,
              enabled = state.status != TaskProgressStatus.RUNNING,
              onClick = { state.formats.firstOrNull { !it.isAudioOnly }?.let(onSelectFormat) },
              label = { Text("Best", maxLines = 1, softWrap = false) },
            )
          }
          items(listOf(1080, 720, 480)) { height ->
            val format = state.formats.firstOrNull { !it.isAudioOnly && it.label.startsWith("${height}p") }
            FilterChip(
              selected = format != null && state.selectedFormat == format,
              enabled = format != null && state.status != TaskProgressStatus.RUNNING,
              onClick = { format?.let(onSelectFormat) },
              label = { Text("${height}p", maxLines = 1, softWrap = false) },
            )
          }
          item {
            val audio = state.formats.firstOrNull { it.isAudioOnly }
            FilterChip(
              selected = audio != null && state.selectedFormat == audio,
              enabled = audio != null && state.status != TaskProgressStatus.RUNNING,
              onClick = { audio?.let(onSelectFormat) },
              label = { Text("M4A", maxLines = 1, softWrap = false) },
            )
          }
        }
        if (state.formats.isEmpty()) {
          Text("Instant Download uses the best MP4 stream available. Fetch qualities to choose a specific resolution.",
            style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
        } else {
          Text(
            state.selectedFormat?.let { "${it.label} • ${it.estimatedSize}" } ?: "${state.formats.size} real formats found",
            style = MaterialTheme.typography.bodySmall,
            color = spec.textSecondary,
          )
        }
      }

      KlyroCard {
        Text("Clip range", style = MaterialTheme.typography.titleMedium)
        Text("Leave both empty to download the full video.", style = MaterialTheme.typography.bodySmall, color = spec.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KlyroTextField(
            value = state.startTimestamp, onValueChange = onStartChange,
            label = "Start", placeholder = "00:00", leadingIcon = Icons.Rounded.ContentCut,
            isMonospace = true, modifier = Modifier.weight(1f).testTag("downloader_start_input"),
          )
          KlyroTextField(
            value = state.endTimestamp, onValueChange = onEndChange,
            label = "End", placeholder = "00:30", leadingIcon = Icons.Rounded.ContentCut,
            isMonospace = true, modifier = Modifier.weight(1f).testTag("downloader_end_input"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(5, 10, 15, 30).forEach { offset ->
            FilterChip(
              selected = false,
              onClick = {
                val start = SampleKlyroCatalog.parseTimestampToSeconds(state.startTimestamp) ?: 0
                onEndChange(SampleKlyroCatalog.formatSeconds(start + offset))
                if (state.startTimestamp.isBlank()) onStartChange("00:00")
              },
              label = { Text("+${offset}s") },
            )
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
            TaskProgressStatus.RUNNING -> KlyroButton(
              text = "Cancel", icon = Icons.Rounded.Close, outlined = true,
              onClick = onCancelDownload, modifier = Modifier.fillMaxWidth().testTag("downloader_cancel_button"),
            )
            TaskProgressStatus.COMPLETED -> {
              if (state.selectedFormat?.isAudioOnly != true) {
                KlyroButton(
                  text = "Open in Editor", icon = Icons.Rounded.ContentCut, outlined = true,
                  onClick = onOpenInEditor, modifier = Modifier.fillMaxWidth().testTag("downloader_open_editor_button"),
                )
              }
              KlyroButton(
                text = "Share", icon = Icons.Rounded.Share, outlined = true,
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
                modifier = Modifier.fillMaxWidth(),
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
private fun TextButtonPill(label: String, onClick: () -> Unit) {
  Surface(shape = CircleShape, color = LocalKlyroThemeSpec.current.elevatedSurface, onClick = onClick) {
    Text(label, modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), color = LocalKlyroThemeSpec.current.textPrimary)
  }
}
