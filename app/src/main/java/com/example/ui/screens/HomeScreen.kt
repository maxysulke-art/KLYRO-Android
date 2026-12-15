package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SculptedCard

@Composable
fun HomeScreen(onOpenTranscript: () -> Unit, onOpenEditor: () -> Unit) {
  Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text("Your video workspace", style = MaterialTheme.typography.headlineMedium)
      Text("Turn long videos into the exact clips you need.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    SculptedCard(Modifier.fillMaxWidth()) {
      Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Start with a transcript", style = MaterialTheme.typography.titleLarge)
        Text("Paste timestamps, clip notes and a YouTube link. KLYRO will find the clip ranges.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onOpenTranscript, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 15.dp)) {
          androidx.compose.material3.Icon(Icons.Rounded.ContentPaste, null); Text("  Paste transcript")
        }
      }
    }
    SculptedCard(Modifier.fillMaxWidth()) {
      Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Continue editing", style = MaterialTheme.typography.titleLarge)
        Text("Review your ranges, choose clips, and export them together.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onOpenEditor, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 15.dp)) {
          androidx.compose.material3.Icon(Icons.Rounded.Movie, null); Text("  Open clip editor")
        }
      }
    }
  }
}
