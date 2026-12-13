package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.KlyroOrganicIconBadge
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroVisualStyle
import com.example.ui.theme.ThemeDefinitions

@Composable
fun AppearanceScreen(style: KlyroVisualStyle, mode: KlyroColorMode, onStyleChange: (KlyroVisualStyle) -> Unit,
  onModeChange: (KlyroColorMode) -> Unit, onBack: () -> Unit) {
  Scaffold(containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar(title = "Appearance", subtitle = "MAKE KLYRO YOURS", onBack = onBack, trailingBadgeText = "CUSTOMIZE") }) { insets ->
    LazyColumn(Modifier.fillMaxSize().padding(insets), contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 116.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(bottom = 8.dp)) {
          Text("Choose your interface", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
          Text("Preview each design live. Your selection applies across KLYRO.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      item {
        Text("COLOUR MODE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
          KlyroColorMode.entries.forEach { option -> FilterChip(selected = mode == option, onClick = { onModeChange(option) }, label = { Text(option.title) }) }
        }
      }
      item { Spacer(Modifier.height(4.dp)); Text("VISUAL STYLE · 6 SYSTEMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
      items(KlyroVisualStyle.entries) { option ->
        val selected = style == option
        val preview = ThemeDefinitions.resolve(option, mode)
        Surface(onClick = { onStyleChange(option) }, shape = RoundedCornerShape(preview.cornerRadius),
          color = preview.surface, border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) preview.accent else preview.outline)) {
          Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              KlyroOrganicIconBadge(Icons.Rounded.Brush, option.title, tint = preview.textPrimary, size = 42.dp)
              Column(Modifier.weight(1f)) {
                Text(option.title, style = MaterialTheme.typography.titleMedium, color = preview.textPrimary)
                Text(option.description, style = MaterialTheme.typography.bodySmall, color = preview.textSecondary)
              }
              if (selected) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = preview.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Box(Modifier.weight(1f).height(38.dp).background(preview.background, RoundedCornerShape(8.dp)).padding(5.dp)) {
                Box(Modifier.fillMaxWidth(.72f).height(8.dp).background(preview.accent, RoundedCornerShape(5.dp)))
                Box(Modifier.fillMaxWidth(.42f).height(6.dp).padding(top = 2.dp).background(preview.textSecondary, RoundedCornerShape(5.dp)))
              }
              Box(Modifier.size(38.dp).background(preview.accent, RoundedCornerShape(9.dp)))
              Box(Modifier.size(38.dp).background(preview.elevatedSurface, RoundedCornerShape(9.dp)).background(preview.gradientStart.copy(alpha=.18f), RoundedCornerShape(9.dp)))
            }
          }
        }
      }
    }
  }
}
