package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SculptedCard

@Composable
fun SettingsScreen() {
  Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Text("Settings", style = MaterialTheme.typography.headlineMedium)
    SculptedCard(Modifier.fillMaxWidth()) {
      Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Setting("Export location", "Movies/KLYRO_Exports")
        Setting("Export format", "MP4")
        Setting("Batch processing", "Sequential • one source download")
        Setting("Audio", "Each clip uses its own mute setting")
      }
    }
    Text("Exports are processed on this device. Keep KLYRO installed until background work finishes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun Setting(title: String, value: String) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
