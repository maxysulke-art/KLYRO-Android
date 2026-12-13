package com.example.ui.screens

import com.example.ui.theme.LocalKlyroThemeSpec

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Mp4ImporterState
import com.example.model.TaskProgressStatus
import com.example.ui.components.KlyroActionButton
import com.example.ui.components.KlyroPillInput
import androidx.compose.ui.platform.LocalClipboardManager
import com.example.ui.components.KlyroButton
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Mp4ImporterScreen(
  state: Mp4ImporterState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onStartImport: () -> Unit,
  onCancelImport: () -> Unit,
  onOpenInEditor: () -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
    if (uri != null) { onUrlChange(uri.toString()); onStartImport() }
  }
  val thumbnail by produceState<android.graphics.Bitmap?>(null, state.urlInput, state.status) {
    value = null
    if (state.status == TaskProgressStatus.COMPLETED && state.urlInput.startsWith("content://")) {
      value = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
          retriever.setDataSource(context, Uri.parse(state.urlInput))
          retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) { null } finally { retriever.release() }
      }
    }
  }
  Scaffold(
    containerColor = com.example.ui.theme.LocalKlyroThemeSpec.current.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = { KlyroTopBar(title = "MP4 Importer", subtitle = "DEVICE VIDEO IMPORT", onBack = onBack) },
  ) { innerPadding ->
    Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      Column(Modifier.fillMaxSize().widthIn(max = 600.dp).verticalScroll(rememberScrollState())
        .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KlyroCard {
          Text("Import a video from your device", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
          Spacer(Modifier.height(8.dp))
          Text("Choose a local video. KLYRO reads its real duration, resolution, file size and preview frame.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(Modifier.height(16.dp))
          KlyroActionButton(text = "Select Video from Device", icon = Icons.Rounded.VideoLibrary,
            onClick = { picker.launch(arrayOf("video/*")) },
            modifier = Modifier.fillMaxWidth().testTag("mp4_import_button"))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KlyroPillInput(value = state.urlInput, onValueChange = onUrlChange, placeholder = "Direct MP4 URL…",
              leadingIcon = Icons.Rounded.VideoLibrary, modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = {
              clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(onUrlChange)
            }) { Text("Paste") }
          }
          KlyroActionButton(text = "Fetch MP4", onClick = onStartImport,
            enabled = state.urlInput.isNotBlank() && state.status != TaskProgressStatus.RUNNING)
        }
        if (state.status == TaskProgressStatus.RUNNING) {
          KlyroCard {
            Text("Reading video metadata…", color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text("The original file is not copied or re-encoded during import.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            KlyroButton(text = "Cancel", icon = Icons.Rounded.VideoLibrary, onClick = onCancelImport,
              modifier = Modifier.fillMaxWidth().testTag("mp4_cancel_button"), outlined = true)
          }
        }
        if (state.status == TaskProgressStatus.FAILED || state.status == TaskProgressStatus.CANCELLED) {
          KlyroCard { Text(state.statusMessage, color = MaterialTheme.colorScheme.error) }
        }
        if (state.status == TaskProgressStatus.COMPLETED) {
          KlyroCard() {
            Text("Selected video", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            thumbnail?.let { frame ->
              Image(frame.asImageBitmap(), contentDescription = "Selected video thumbnail",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)))
              Spacer(Modifier.height(10.dp))
            }
            Text(state.statusMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("File size: ${state.downloadedMb}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            KlyroButton(text = "Open in Local Video Editor", icon = Icons.Rounded.VideoLibrary,
              onClick = onOpenInEditor, modifier = Modifier.fillMaxWidth().testTag("mp4_open_editor_button"), outlined = true)
          }
        }
      }
    }
  }
}
