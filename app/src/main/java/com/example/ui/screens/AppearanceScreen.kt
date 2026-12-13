package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroVisualStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
  style: KlyroVisualStyle,
  mode: KlyroColorMode,
  onStyleChange: (KlyroVisualStyle) -> Unit,
  onModeChange: (KlyroColorMode) -> Unit,
  onBack: () -> Unit,
) {
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar(title = "Appearance", subtitle = "MAKE KLYRO YOURS", onBack = onBack, trailingBadgeText = "CUSTOMIZE") }
  ) { insets ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(insets),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(bottom = 8.dp)) {
          Text("Choose your interface", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
          Text("Every style is designed to keep controls readable and easy to use.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      item {
        Text("COLOUR MODE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
          KlyroColorMode.entries.forEach { option ->
            FilterChip(selected = mode == option, onClick = { onModeChange(option) }, label = { Text(option.title) })
          }
        }
      }
      item {
        Spacer(Modifier.height(4.dp))
        Text("VISUAL STYLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
      }
      items(KlyroVisualStyle.entries) { option ->
        val selected = style == option
        Surface(
          onClick = { onStyleChange(option) },
          shape = RoundedCornerShape(if (style == KlyroVisualStyle.BRUTALISM) 8.dp else 18.dp),
          color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(option.title, style = MaterialTheme.typography.titleMedium, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
              Text(option.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) Text("SELECTED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
          }
        }
      }
    }
  }
}
