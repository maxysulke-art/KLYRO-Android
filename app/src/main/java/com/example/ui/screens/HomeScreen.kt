package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import com.example.ui.components.KlyroTopBar
import androidx.compose.ui.unit.dp
import com.example.model.RecentProject
import com.example.ui.components.KlyroActionButton
import com.example.ui.components.KlyroBentoCard
import com.example.ui.components.KlyroOrganicIconBadge
import com.example.ui.components.KlyroPillInput
import com.example.ui.theme.LocalKlyroThemeSpec

@Composable
fun HomeScreen(
  recentProjects: List<RecentProject>,
  onNavigateToYouTubePlanner: () -> Unit,
  onNavigateToDownloader: () -> Unit,
  onNavigateToMp4Importer: () -> Unit,
  onNavigateToEditor: () -> Unit,
  onOpenLibrary: () -> Unit,
  onOpenAppearance: () -> Unit,
  onPasteUrl: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var urlInput by remember { mutableStateOf("") }
  val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
    androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
  ) { com.example.viewmodel.RecentDownloadsRefresh.request() }
  androidx.compose.runtime.LaunchedEffect(Unit) {
    val required = when {
      android.os.Build.VERSION.SDK_INT >= 33 -> arrayOf(android.Manifest.permission.READ_MEDIA_VIDEO)
      android.os.Build.VERSION.SDK_INT >= 29 -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
      else -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
    val missing = required.filter { androidx.core.content.ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
    if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    else com.example.viewmodel.RecentDownloadsRefresh.request()
  }
  val spec = LocalKlyroThemeSpec.current
  val lightInk = spec.isLight || spec.style == com.example.ui.theme.KlyroVisualStyle.NEOBRUTALISM ||
    spec.style == com.example.ui.theme.KlyroVisualStyle.FLAT_EDITORIAL ||
    spec.style == com.example.ui.theme.KlyroVisualStyle.BOLD_POP_BENTO
  val cards = when (spec.style) {
    com.example.ui.theme.KlyroVisualStyle.ORION_EXPRESSIVE -> if (spec.isLight) listOf(Color(0xFFDCE8F4), Color(0xFFEBDDED), Color(0xFFD8ECE8), Color(0xFFDCEBDD)) else listOf(Color(0xFF17253F), Color(0xFF38223F), Color(0xFF123C3B), Color(0xFF1D402F))
    com.example.ui.theme.KlyroVisualStyle.NEOBRUTALISM -> listOf(Color(0xFFFFD426), Color(0xFF34D353), Color(0xFFFF8C72), Color(0xFFFFFCF4))
    com.example.ui.theme.KlyroVisualStyle.SOFT_NEUMORPHISM -> List(4) { spec.surface }
    com.example.ui.theme.KlyroVisualStyle.LIQUID_GLASS -> if (spec.isLight) listOf(Color(0xFFE1F1F5), Color(0xFFEAE4F8), Color(0xFFF8E7E0), Color(0xFFE2EAF6)) else listOf(Color(0xB8294058), Color(0xB83D315A), Color(0xB82D555A), Color(0xB849465C))
    com.example.ui.theme.KlyroVisualStyle.BOLD_POP_BENTO -> listOf(Color(0xFFDDF948), Color(0xFFFF63B8), Color(0xFF2CE574), Color(0xFF4B8BF5))
    com.example.ui.theme.KlyroVisualStyle.FLAT_EDITORIAL -> listOf(Color(0xFFE3EBD7), Color(0xFFDDE8C8), Color(0xFFEDF4E2), Color(0xFFD4E3BD))
  }
  val ink = if (lightInk) Color(0xFF141612) else Color.White
  val badgeInk = if (spec.style == com.example.ui.theme.KlyroVisualStyle.ORION_EXPRESSIVE || spec.style == com.example.ui.theme.KlyroVisualStyle.NEOBRUTALISM || spec.style == com.example.ui.theme.KlyroVisualStyle.BOLD_POP_BENTO || spec.style == com.example.ui.theme.KlyroVisualStyle.FLAT_EDITORIAL) Color(0xFF141612) else ink
  Column(Modifier.fillMaxSize().background(spec.background).statusBarsPadding().padding(horizontal = 16.dp)) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF7CE3A0), modifier = Modifier.size(36.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MovieCreation, null, tint = Color(0xFF132019), modifier = Modifier.size(22.dp)) }
      }
      Text("Klyro", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
      Surface(onClick = onOpenLibrary, shape = CircleShape, color = spec.surface, border = androidx.compose.foundation.BorderStroke(1.dp, spec.outline.copy(alpha = .45f))) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Icon(Icons.Rounded.VideoLibrary, null, tint = spec.textPrimary, modifier = Modifier.size(16.dp))
          Text("Library", color = spec.textPrimary, style = MaterialTheme.typography.labelMedium)
        }
      }
      Surface(onClick = onOpenAppearance, shape = CircleShape, color = spec.surface, border = androidx.compose.foundation.BorderStroke(1.dp, spec.outline.copy(alpha = .45f))) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Icon(Icons.Rounded.Tune, null, tint = spec.textPrimary, modifier = Modifier.size(16.dp))
          Text("Customize", color = spec.textPrimary, style = MaterialTheme.typography.labelMedium)
        }
      }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KlyroPillInput(value = urlInput, onValueChange = { urlInput = it }, placeholder = "Paste YouTube link…", leadingIcon = Icons.Rounded.ContentPaste, modifier = Modifier.weight(1f))
      TextButton(onClick = { (clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() } ?: urlInput.takeIf { it.isNotBlank() })?.let { urlInput = it; onPasteUrl(it) } }) { Text("Paste", fontWeight = FontWeight.Bold) }
    }
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp).align(Alignment.CenterHorizontally),
      contentPadding = PaddingValues(top = 16.dp, bottom = 116.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        KlyroBentoCard(containerColor = cards[0], contentPadding = PaddingValues(20.dp), modifier = Modifier.clickable(onClick = onNavigateToDownloader)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.Download, "YouTube Clip Fetcher", size = 54.dp, tint = badgeInk)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text("YouTube Clip Fetcher", color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text("Paste a URL · extract Start → End clips", color = ink.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
              Text("yt-dlp + FFmpeg", color = ink.copy(alpha = .68f), style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          KlyroBentoCard(Modifier.weight(1f).clickable(onClick = onNavigateToEditor), containerColor = cards[1], contentPadding = PaddingValues(18.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.ContentCut, "Video Editor", size = 46.dp, tint = badgeInk)
            Spacer(Modifier.height(12.dp))
            Text("Video Editor", color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("9:16 crop · trim · mute · speed", color = ink.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
          }
          KlyroBentoCard(Modifier.weight(1f).clickable(onClick = onNavigateToYouTubePlanner), containerColor = cards[2], contentPadding = PaddingValues(18.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.Schedule, "Timestamp Planner", size = 46.dp, tint = ink)
            Spacer(Modifier.height(12.dp))
            Text("Timestamp Planner", color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Stage retention spikes", color = ink.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
          }
        }
      }
      item {
        KlyroBentoCard(containerColor = cards[3], contentPadding = PaddingValues(20.dp), modifier = Modifier.clickable(onClick = onOpenLibrary)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.VideoLibrary, "Import and Library", size = 54.dp, tint = ink)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Import & Library", color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text("Import local MP4s or browse Movies/KLYRO", color = ink.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
              Text("${recentProjects.size} clips saved", color = ink.copy(alpha = .68f), style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
fun LibraryScreen(recentProjects: List<RecentProject>, onOpenProject: (RecentProject) -> Unit, onImport: () -> Unit, onBack: () -> Unit) {
  Scaffold(containerColor = MaterialTheme.colorScheme.background,
    topBar = { KlyroTopBar("Library", "MOVIES/KLYRO", onBack = onBack) }) { insets ->
    if (recentProjects.isEmpty()) {
      Box(Modifier.fillMaxSize().padding(insets).padding(24.dp), contentAlignment = Alignment.Center) {
        KlyroBentoCard {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.VideoLibrary, "Movies KLYRO", size = 54.dp)
            Text("No clips saved yet", style = MaterialTheme.typography.titleLarge)
            Text("Videos saved to Movies/KLYRO will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            KlyroActionButton("Import MP4", onImport, icon = Icons.Rounded.VideoLibrary)
          }
        }
      }
    } else {
      LazyColumn(Modifier.fillMaxSize().padding(insets), contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 116.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { KlyroActionButton("Import MP4", onImport, icon = Icons.Rounded.VideoLibrary) }
        items(recentProjects, key = { it.id }) { project -> RecentProjectCard(project) { onOpenProject(project) } }
      }
    }
  }
}

@Composable
private fun RecentProjectCard(project: RecentProject, onEdit: () -> Unit) {
  val context = LocalContext.current
  val uri = Uri.parse(project.id)
  val thumbnail by produceState<Bitmap?>(null, project.id) {
    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 29) context.contentResolver.loadThumbnail(uri, Size(480, 270), null)
        else MediaMetadataRetriever().let { retriever ->
          try {
            if (uri.scheme == "file") retriever.setDataSource(uri.path!!) else retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          } finally { retriever.release() }
        }
      }.getOrNull()
    }
  }
  KlyroBentoCard(contentPadding = PaddingValues(12.dp)) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.size(width = 116.dp, height = 76.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        thumbnail?.let { Image(it.asImageBitmap(), project.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Surface(Modifier.align(Alignment.BottomEnd).padding(4.dp), shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = .78f)) {
          Text("%02d:%02d".format(project.durationSeconds / 60, project.durationSeconds % 60), color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("${project.resolution} · ${project.fileSizeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      TextButton(onClick = onEdit) { Text("Edit") }
      TextButton(onClick = {
        val share = Intent(Intent.ACTION_SEND).apply { type = "video/*"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        runCatching { context.startActivity(Intent.createChooser(share, "Share video")) }
      }) { Text("Share") }
      TextButton(onClick = {
        runCatching { if (uri.scheme == "file") java.io.File(uri.path!!).delete() else context.contentResolver.delete(uri, null, null) > 0 }
          .onFailure { android.widget.Toast.makeText(context, "Could not delete this video.", android.widget.Toast.LENGTH_SHORT).show() }
      }) { Text("Delete") }
    }
  }
}
