package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bulk.BulkClipBatchStatus
import com.example.bulk.BulkClipItem
import com.example.ui.theme.SculptedCard

@Composable
fun EditorScreen(
  clips: List<BulkClipItem>,
  sourceUrl: String,
  batch: BulkClipBatchStatus,
  onClipToggle: (Int, Boolean) -> Unit,
  onStartBatch: () -> Unit,
) {
  val selected = clips.count { it.selected }
  Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Clip editor", style = MaterialTheme.typography.headlineMedium)
    Text(if (sourceUrl.isBlank()) "Add a transcript first." else "$selected of ${clips.size} clips selected", color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (batch.running || batch.error != null || batch.outputUris.isNotEmpty()) {
      SculptedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(batch.message, style = MaterialTheme.typography.titleMedium)
          LinearProgressIndicator(progress = { batch.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
          if (batch.totalClips > 0) Text("Clip ${batch.currentClip} / ${batch.totalClips}")
          batch.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
          if (batch.outputUris.isNotEmpty()) Text("${batch.outputUris.size} clips saved to Movies/KLYRO_Exports", color = MaterialTheme.colorScheme.primary)
        }
      }
    }
    if (clips.isEmpty()) {
      SculptedCard(Modifier.fillMaxWidth()) {
        Text("No clips yet. Open Transcript and paste your timestamp notes.", Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(clips) { index, clip ->
          Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
              Checkbox(clip.selected, { onClipToggle(index, it) })
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(clip.title, style = MaterialTheme.typography.titleSmall)
                Text("${time(clip.startMs)} – ${time(clip.endMs)}  •  ${clip.durationMs / 1000} sec", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (clip.muteAudio) Text("Audio muted", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
      Button(onClick = onStartBatch, Modifier.fillMaxWidth(), enabled = selected > 0 && sourceUrl.isNotBlank() && !batch.running, contentPadding = PaddingValues(vertical = 14.dp)) {
        Text(if (batch.running) "Exporting…" else "Export $selected selected clips")
      }
    }
  }
}

private fun time(ms: Long): String {
  val s = (ms / 1000L).coerceAtLeast(0L)
  return "%02d:%02d:%02d".format(s / 3600L, s % 3600L / 60L, s % 60L)
}
