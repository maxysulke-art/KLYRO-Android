package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bulk.BulkClipItem
import com.example.bulk.BulkClipParser
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.SculptedCard

@Composable
fun TranscriptScreen(onClipsParsed: (String, List<BulkClipItem>) -> Unit) {
  var url by remember { mutableStateOf("") }
  var transcript by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Text("Transcript", style = MaterialTheme.typography.headlineMedium)
    Text("Paste the source link and your transcript or clip notes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    SculptedCard(Modifier.fillMaxWidth()) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(url, { url = it; error = null }, Modifier.fillMaxWidth(), label = { Text("YouTube URL") }, placeholder = { Text("https://youtu.be/...") }, singleLine = true)
        RecessedWell(Modifier.fillMaxWidth()) {
          OutlinedTextField(
            transcript, { transcript = it; error = null }, Modifier.fillMaxWidth().heightIn(min = 230.dp),
            label = { Text("Transcript and clip notes") },
            placeholder = { Text("00:12 - 00:28\nWhat Happens: The key moment\n\n00:45 - 01:03\nText Hook: A strong opening") },
            minLines = 8,
          )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
          onClick = {
            val result = BulkClipParser.parse(transcript, url.trim().takeIf(String::isNotBlank))
            when {
              result.clips.isEmpty() -> error = "No valid time ranges found. Use 00:12 - 00:28 format."
              result.sourceUrl.isNullOrBlank() -> error = "Add a YouTube URL so KLYRO knows which video to download."
              else -> { error = null; onClipsParsed(result.sourceUrl, result.clips) }
            }
          },
          modifier = Modifier.fillMaxWidth(),
          enabled = transcript.isNotBlank(),
        ) { Text("Find clip ranges") }
      }
    }
  }
}
