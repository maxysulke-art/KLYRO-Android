package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bulk.data.BulkDownloadFormat
import com.example.bulk.data.BulkDownloadItem
import com.example.bulk.data.BulkDownloadStatus
import com.example.viewmodel.BulkDownloadViewModel

@Composable
fun BulkDownloadQueueScreen(viewModel: BulkDownloadViewModel = viewModel()) {
  val queue by viewModel.items.collectAsState()
  val feedback by viewModel.feedback.collectAsState()
  var links by rememberSaveable { mutableStateOf("") }
  var selectedFormat by rememberSaveable { mutableStateOf(BulkDownloadFormat.MP4_1080) }

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Bulk Download", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    Text("Paste one YouTube or Shorts link per line.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedTextField(
      value = links,
      onValueChange = { links = it },
      modifier = Modifier.fillMaxWidth(),
      minLines = 3,
      maxLines = 5,
      label = { Text("YouTube links") },
      placeholder = { Text("https://youtu.be/...") },
      shape = RoundedCornerShape(14.dp),
    )
    Text("Output format", style = MaterialTheme.typography.titleSmall)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      FormatChoice("1080p MP4", BulkDownloadFormat.MP4_1080, selectedFormat) { selectedFormat = it }
      FormatChoice("720p MP4", BulkDownloadFormat.MP4_720, selectedFormat) { selectedFormat = it }
      FormatChoice("Audio M4A", BulkDownloadFormat.AUDIO_M4A, selectedFormat) { selectedFormat = it }
    }
    Button(
      onClick = { viewModel.addToQueue(links, selectedFormat) },
      modifier = Modifier.fillMaxWidth(),
      enabled = links.isNotBlank(),
    ) { Text("Add to Queue") }
    if (feedback != null) {
      Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Queue (${queue.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      OutlinedButton(onClick = viewModel::clearFinished) { Text("Clear finished") }
    }
    if (queue.isEmpty()) {
      Text("Your queue is empty.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(queue, key = { it.id }) { item ->
          QueueItemCard(item = item, onDelete = { viewModel.delete(item.id) })
        }
      }
    }
  }
}

@Composable
private fun FormatChoice(
  label: String,
  format: BulkDownloadFormat,
  selected: BulkDownloadFormat,
  onSelect: (BulkDownloadFormat) -> Unit,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    RadioButton(selected = selected == format, onClick = { onSelect(format) })
    Text(label, style = MaterialTheme.typography.bodyMedium)
  }
}

@Composable
private fun QueueItemCard(item: BulkDownloadItem, onDelete: () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = item.url.let { if (it.length > 48) "${it.take(43)}…" else it },
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          style = MaterialTheme.typography.bodySmall,
        )
        Text(item.status.displayLabel(), style = MaterialTheme.typography.labelMedium, color = statusColor(item.status))
        OutlinedButton(onClick = onDelete) { Text("Delete") }
      }
      Text(item.format.displayLabel(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (item.status == BulkDownloadStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
        Text(item.errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }
    }
  }
}

@Composable
private fun statusColor(status: BulkDownloadStatus) = when (status) {
  BulkDownloadStatus.FAILED -> MaterialTheme.colorScheme.error
  BulkDownloadStatus.DONE -> MaterialTheme.colorScheme.tertiary
  else -> MaterialTheme.colorScheme.primary
}

private fun BulkDownloadStatus.displayLabel(): String = when (this) {
  BulkDownloadStatus.QUEUED -> "Queued"
  BulkDownloadStatus.DOWNLOADING -> "Downloading"
  BulkDownloadStatus.DONE -> "Done"
  BulkDownloadStatus.FAILED -> "Failed"
}

private fun BulkDownloadFormat.displayLabel(): String = when (this) {
  BulkDownloadFormat.MP4_1080 -> "1080p MP4"
  BulkDownloadFormat.MP4_720 -> "720p MP4"
  BulkDownloadFormat.AUDIO_M4A -> "Audio M4A"
}
