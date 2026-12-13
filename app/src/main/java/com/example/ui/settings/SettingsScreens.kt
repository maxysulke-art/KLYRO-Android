package com.example.ui.settings

import android.os.Environment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.FilterChip
import com.example.ui.theme.KlyroColorMode
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SettingsPreferences
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.KlyroBentoCard
import com.example.ui.components.KlyroOrganicIconBadge
import com.example.ui.components.KlyroQuickToggleGrid
import com.example.ui.components.KlyroQuickToggleItem
import com.example.ui.theme.LocalKlyroThemeSpec
import java.io.File

enum class SettingsPage(val title: String, val subtitle: String, val route: String) {
  ACCOUNT("Account & Sync", "LOCAL PROFILE", "settings/account"),
  DOWNLOAD("Download Settings", "DOWNLOAD PREFERENCES", "settings/download"),
  PLAYER("Player Settings", "PLAYBACK", "settings/player"),
  EDITOR("Editor Defaults", "EXPORT DEFAULTS", "settings/editor"),
  GENERAL("General Settings", "APP BEHAVIOUR", "settings/general"),
  STORAGE("Storage & Library", "DEVICE STORAGE", "settings/storage"),
  ABOUT("About KLYRO", "VERSION & CREDITS", "settings/about")
}

private data class SettingEntry(val page: SettingsPage, val description: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val entries = listOf(
  SettingEntry(SettingsPage.DOWNLOAD, "Quality, folder and yt-dlp updates", Icons.Rounded.Download),
  SettingEntry(SettingsPage.EDITOR, "Canvas and export defaults", Icons.Rounded.Movie),
  SettingEntry(SettingsPage.STORAGE, "Manage saved videos and cache", Icons.Rounded.Storage),
  SettingEntry(SettingsPage.ABOUT, "Version and engine credits", Icons.Rounded.Info),
)

@Composable
fun SettingsHubScreen(
  prefs: SettingsPreferences,
  setBoolean: (String, Boolean) -> Unit,
  setString: (String, String) -> Unit,
  colorMode: KlyroColorMode,
  onColorModeChange: (KlyroColorMode) -> Unit,
  onOpen: (SettingsPage) -> Unit,
) {
  Scaffold(containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar("Settings", "KLYRO PREFERENCES") }) { pad ->
    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 116.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      item {
        KlyroBentoCard(containerColor = Color(0xFF171C22), showCornerBlob = false) {
          Text(
            "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            "KLYRO Studio • Native Engines Active",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFD7E2DA),
          )
        }
      }
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Quick controls", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Text("Your studio defaults, saved on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        KlyroQuickToggleGrid(
          toggles = listOf(
            KlyroQuickToggleItem("crop", "Auto 9:16", Icons.Rounded.Movie, prefs.editorAspectRatio == "9:16"),
            KlyroQuickToggleItem("mute", "Mute Audio", Icons.Rounded.PlayCircle, prefs.defaultMute),
            KlyroQuickToggleItem("clipboard", "Clipboard", Icons.Rounded.ContentPaste, prefs.clipboardAutoDetect),
          ),
          onToggle = { id, value ->
            when (id) {
              "crop" -> setString("editor_ratio", if (value) "9:16" else "16:9")
              "mute" -> setBoolean("default_mute", value)
              "clipboard" -> setBoolean("clipboard", value)
            }
          },
          modifier = Modifier.padding(top = 12.dp),
        )
      }
      item {
        Text("THEME MODE", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
          listOf(KlyroColorMode.AMOLED, KlyroColorMode.DARK, KlyroColorMode.LIGHT).forEach { mode ->
            FilterChip(selected = colorMode == mode, onClick = { onColorModeChange(mode) }, label = { Text(mode.title) })
          }
        }
      }
      item { Text("STUDIO SETTINGS", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant) }
      items(entries.chunked(2)) { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          pair.forEach { item ->
            KlyroBentoCard(
              modifier = Modifier.weight(1f).clickable { onOpen(item.page) },
              contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
            ) {
              KlyroOrganicIconBadge(item.icon, item.page.title, size = 42.dp)
              Text(item.page.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingCard(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
  Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun SettingsDetailScreen(page: SettingsPage, prefs: SettingsPreferences, setString: (String, String) -> Unit,
  setBoolean: (String, Boolean) -> Unit, onBack: () -> Unit) {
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
  Scaffold(containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar(page.title, page.subtitle, onBack = onBack, trailingBadgeText = "SETTINGS") }) { pad ->
    LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 116.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      item {
        when (page) {
          SettingsPage.ACCOUNT -> {
            Text("Local account", style = MaterialTheme.typography.titleLarge)
            Text("KLYRO currently has no sign-in or cloud-sync service. Your preferences and media remain on this device.",
              color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          SettingsPage.DOWNLOAD -> {
            Text("Default video quality")
            Choice("Quality", prefs.downloadQuality, listOf("Best available", "2160p", "1440p", "1080p", "720p", "480p")) { setString("quality", it) }
            Text("Download directory")
            OutlinedTextField(prefs.downloadDirectory, { setString("directory", it) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Toggle("Automatically update yt-dlp", prefs.autoUpdateYtDlp) { setBoolean("auto_ytdlp", it) }
          }
          SettingsPage.PLAYER -> {
            Toggle("Autoplay", prefs.autoplay) { setBoolean("autoplay", it) }
            Toggle("Mute by default", prefs.defaultMute) { setBoolean("default_mute", it) }
            Choice("Playback speed", prefs.playbackSpeed, listOf("0.5x", "0.75x", "1.0x", "1.25x", "1.5x", "2.0x")) { setString("speed", it) }
          }
          SettingsPage.EDITOR -> {
            Choice("Default aspect ratio", prefs.editorAspectRatio, listOf("9:16", "16:9", "1:1")) { setString("editor_ratio", it) }
            Choice("Default export FPS", prefs.exportFps, listOf("24", "30", "60")) { setString("fps", it) }
            Choice("Default export bitrate", prefs.exportBitrate, listOf("8 Mbps", "12 Mbps", "16 Mbps", "24 Mbps")) { setString("bitrate", it) }
          }
          SettingsPage.GENERAL -> {
            Toggle("Notifications", prefs.notifications) { setBoolean("notifications", it) }
            Toggle("Clipboard auto-detect", prefs.clipboardAutoDetect) { setBoolean("clipboard", it) }
          }
          SettingsPage.STORAGE -> {
            Text("Movies/KLYRO", style = MaterialTheme.typography.titleMedium)
            Text("Folder size: ${formatBytes(folderBytes)}")
            Text("App cache: ${formatBytes(cacheBytes)}")
            Button(onClick = { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }; refreshStorage() }) { Text("Clear Cache") }
            Text("Only the app cache is cleared. Downloaded videos are kept.", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          SettingsPage.ABOUT -> {
            Text("KLYRO 1.0", style = MaterialTheme.typography.headlineSmall)
            Text("Version code 1")
            Text("Video extraction: yt-dlp (youtubedl-android 0.18.1)")
            Text("Media processing: FFmpeg")
            Text("Playback and editing: AndroidX Media3")
          }
        }
      }
    }
  }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    Switch(checked, onChange)
  }
}

@Composable
private fun Choice(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    OutlinedTextField(value = selected, onValueChange = {}, readOnly = true, label = { Text(label) },
      modifier = Modifier.fillMaxWidth().clickable { expanded = true })
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false }) }
    }
  }
}

private fun formatBytes(bytes: Long): String = when {
  bytes >= 1_073_741_824L -> "%.2f GB".format(bytes / 1_073_741_824.0)
  bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
  bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
  else -> "$bytes B"
}
