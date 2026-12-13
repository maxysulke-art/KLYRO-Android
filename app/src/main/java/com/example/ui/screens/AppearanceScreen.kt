package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.KlyroOrganicIconBadge
import com.example.ui.components.KlyroBentoCard
import com.example.ui.theme.LocalKlyroThemeSpec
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
          KlyroColorMode.entries.forEach { option ->
            FilterChip(selected = mode == option, onClick = { onModeChange(option) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = Color(0xFF7CE3A0),
                selectedLabelColor = Color(0xFF141612),
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
              label = { Text(option.title) })
          }
        }
      }
      item { Spacer(Modifier.height(4.dp)); Text("VISUAL STYLE · 6 SYSTEMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
      items(KlyroVisualStyle.entries) { option ->
        val selected = style == option
        val preview = ThemeDefinitions.resolve(option, mode)
        CompositionLocalProvider(LocalKlyroThemeSpec provides preview) {
          KlyroBentoCard(
            modifier = Modifier.clickable { onStyleChange(option) },
            containerColor = preview.surface,
            contentPadding = PaddingValues(16.dp),
          ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              KlyroOrganicIconBadge(Icons.Rounded.Brush, option.title, size = 48.dp, tint = preview.textPrimary)
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(option.title, style = MaterialTheme.typography.titleMedium, color = preview.textPrimary, fontWeight = FontWeight.Bold)
                Text(option.description, style = MaterialTheme.typography.bodySmall, color = preview.textSecondary)
              }
              if (selected) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = preview.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
              Box(Modifier.weight(1f).height(48.dp).background(preview.background, RoundedCornerShape(10.dp)).padding(7.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                  Box(Modifier.fillMaxWidth(.72f).height(8.dp).background(preview.textPrimary, RoundedCornerShape(5.dp)))
                  Box(Modifier.fillMaxWidth(.45f).height(6.dp).background(preview.textSecondary, RoundedCornerShape(5.dp)))
                }
              }
              Box(Modifier.size(42.dp).background(preview.accent, RoundedCornerShape(if (preview.isHardShadow) 4.dp else 12.dp)))
              Box(Modifier.size(42.dp).background(preview.elevatedSurface, RoundedCornerShape(if (preview.isHardShadow) 4.dp else 12.dp)),
                contentAlignment = androidx.compose.ui.Alignment.Center) {
                Box(Modifier.fillMaxWidth(.55f).height(5.dp).background(preview.accentVariant, RoundedCornerShape(4.dp)))
              }
            }
          }
        }
      }
    }
  }
}
