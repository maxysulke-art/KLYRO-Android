package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.MaglevDownloaderState
import com.example.model.VideoQuality

@Composable
fun DownloaderTabScreen(
  state: MaglevDownloaderState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onSelectQuality: (VideoQuality) -> Unit,
  onStartDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onOpenInEditor: () -> Unit,
) {
  var bulkMode by rememberSaveable { mutableStateOf(false) }
  Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.Center,
    ) {
      ModeButton("Single", selected = !bulkMode, onClick = { bulkMode = false })
      Spacer(Modifier.padding(horizontal = 4.dp))
      ModeButton("Bulk", selected = bulkMode, onClick = { bulkMode = true })
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
      if (bulkMode) {
        BulkDownloadQueueScreen()
      } else {
        MaglevDownloaderScreen(
          state = state,
          onBack = onBack,
          onUrlChange = onUrlChange,
          onSelectQuality = onSelectQuality,
          onStartDownload = onStartDownload,
          onCancelDownload = onCancelDownload,
          onOpenInEditor = onOpenInEditor,
        )
      }
    }
  }
}

@Composable
private fun ModeButton(label: String, selected: Boolean, onClick: () -> Unit) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
  ) {
    Text(
      text = label,
      color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
      style = MaterialTheme.typography.labelLarge,
      modifier = Modifier.padding(horizontal = 28.dp, vertical = 9.dp),
    )
  }
}
