package com.example.ui.settings

import android.os.Environment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SettingsPreferences
import com.example.ui.components.KlyroBentoCard
import com.example.ui.components.KlyroOrganicIconBadge
import com.example.ui.components.KlyroQuickToggleGrid
import com.example.ui.components.KlyroQuickToggleItem
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroAccentTheme
import com.example.ui.theme.LocalKlyroThemeSpec
import java.io.File

enum class SettingsPage(val title: String, val subtitle: String, val route: String) {
  STORAGE("Storage & Library", "MOVIES/KLYRO", "settings/storage"),
  ABOUT("About KLYRO", "VERSION & CREDITS", "settings/about"),
}

private data class SettingEntry(
  val page: SettingsPage,
  val description: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val entries = listOf(
  SettingEntry(SettingsPage.STORAGE, "Movies/KLYRO and app cache", Icons.Rounded.Storage),
  SettingEntry(SettingsPage.ABOUT, "Version and engine credits", Icons.Rounded.Info),
)

@Composable
fun SettingsHubScreen(
  prefs: SettingsPreferences,
  setBoolean: (String, Boolean) -> Unit,
  setString: (String, String) -> Unit,
  colorMode: KlyroColorMode,
  onColorModeChange: (KlyroColorMode) -> Unit,
  accentTheme: KlyroAccentTheme,
  onAccentThemeChange: (KlyroAccentTheme) -> Unit,
  onOpen: (SettingsPage) -> Unit,
) {
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar("Settings", "KLYRO STUDIO") },
  ) { pad ->
    LazyColumn(
      Modifier.fillMaxSize().padding(pad),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 116.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        KlyroBentoCard(containerColor = Color(0xFF171C22), showCornerBlob = false) {
          Text("Studio essentials", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
          Text("Only the controls used by your workflow.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7E2DA))
        }
      }
      item {
        Text("THEME MODE", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
          listOf(KlyroColorMode.AMOLED, KlyroColorMode.DARK, KlyroColorMode.LIGHT).forEach { mode ->
            FilterChip(
              selected = colorMode == mode,
              onClick = { onColorModeChange(mode) },
              label = { Text(mode.title, maxLines = 1) },
            )
          }
        }
      }
      item {
        Text("ACCENT COLOR", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
          KlyroAccentTheme.entries.forEach { theme ->
            val selected = theme == accentTheme
            Box(Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(theme.primary)
              .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color(0xFF39434D), androidx.compose.foundation.shape.CircleShape)
              .clickable { onAccentThemeChange(theme) }, contentAlignment = Alignment.Center) {
              if (selected) {
                Box(Modifier.size(32.dp).border(1.dp, Color.White.copy(alpha = .9f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                  Icon(Icons.Rounded.Check, contentDescription = "Selected accent", tint = theme.onAccentInk, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
      item {
        Text("DEFAULT QUALITY", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        Choice(
          label = "Default Quality",
          selected = prefs.downloadQuality,
          options = listOf("1080p", "720p", "480p", "360p", "M4A", "Last selected"),
          onSelect = { setString("quality", it) },
        )
        Text(
          "Last selected format: ${prefs.lastSelectedQuality.ifBlank { "None yet" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      item {
        Text("CREATOR DEFAULTS", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        KlyroQuickToggleGrid(
          toggles = listOf(
            KlyroQuickToggleItem("crop", "Auto 9:16", Icons.Rounded.Movie, prefs.editorAspectRatio == "9:16"),
            KlyroQuickToggleItem("mute", "Mute Audio", Icons.Rounded.Movie, prefs.defaultMute),
            KlyroQuickToggleItem("clipboard", "Auto-Clipboard", Icons.Rounded.ContentPaste, prefs.clipboardAutoDetect),
          ),
          onToggle = { id, value ->
            when (id) {
              "crop" -> setString("editor_ratio", if (value) "9:16" else "Original")
              "mute" -> setBoolean("default_mute", value)
              "clipboard" -> setBoolean("clipboard", value)
            }
          },
          modifier = Modifier.padding(top = 8.dp),
        )
      }
      item {
        Text("STORAGE & ABOUT", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
          entries.forEach { entry ->
            KlyroBentoCard(
              modifier = Modifier.fillMaxWidth().clickable { onOpen(entry.page) },
              contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KlyroOrganicIconBadge(entry.icon, entry.page.title, size = 42.dp)
                Column(Modifier.weight(1f)) {
                  Text(entry.page.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SettingsDetailScreen(
  page: SettingsPage,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  var folderBytes by remember { mutableStateOf(0L) }
  var cacheBytes by remember { mutableStateOf(0L) }
  fun sizeOf(file: File): Long {
    if (!file.exists()) return 0L
    if (file.isFile) return file.length()
    return file.listFiles()?.sumOf { sizeOf(it) } ?: 0L
  }
  fun refreshStorage() {
    val movies = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "KLYRO")
    folderBytes = sizeOf(movies)
    cacheBytes = sizeOf(context.cacheDir)
  }
  LaunchedEffect(page) { if (page == SettingsPage.STORAGE) refreshStorage() }
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar(page.title, page.subtitle, onBack = onBack, trailingBadgeText = "SETTINGS") },
  ) { pad ->
    LazyColumn(
      Modifier.fillMaxSize().padding(pad),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 116.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        when (page) {
          SettingsPage.STORAGE -> {
            Text("Movies/KLYRO", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Folder size: ${formatBytes(folderBytes)}")
            Text("App cache: ${formatBytes(cacheBytes)}")
            androidx.compose.material3.Button(onClick = {
              context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
              refreshStorage()
            }) { Text("Clear Cache") }
            Text("Only the app cache is cleared. Your saved videos stay untouched.", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          SettingsPage.ABOUT -> {
            Text("KLYRO Studio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Version 1.0 • Native video workflow")
            Text("Downloader: yt-dlp (youtubedl-android 0.18.1)")
            Text("Clipping and audio: FFmpeg")
            Text("Editing and export: AndroidX Media3 Transformer")
          }
        }
      }
    }
  }
}

@Composable
private fun Choice(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    OutlinedTextField(
      value = selected,
      onValueChange = {},
      readOnly = true,
      label = { Text(label) },
      modifier = Modifier.fillMaxWidth().clickable { expanded = true },
      singleLine = true,
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { option ->
        DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
      }
    }
  }
}

private fun formatBytes(bytes: Long): String = when {
  bytes >= 1_073_741_824L -> "%.2f GB".format(bytes / 1_073_741_824.0)
  bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
  bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
  else -> "$bytes B"
}
