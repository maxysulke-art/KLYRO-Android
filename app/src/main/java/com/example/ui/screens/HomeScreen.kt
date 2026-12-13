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
  onOpenRecentProject: (RecentProject) -> Unit,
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
  Column(Modifier.fillMaxSize().background(LocalKlyroThemeSpec.current.background).statusBarsPadding().padding(horizontal = 16.dp)) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text("KLYRO", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground)
        Text("VIDEO STUDIO", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
      }
      TextButton(onClick = onOpenAppearance) { Text("Customize") }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KlyroPillInput(value = urlInput, onValueChange = { urlInput = it }, placeholder = "Paste YouTube link…", leadingIcon = Icons.Rounded.ContentPaste, modifier = Modifier.weight(1f))
      TextButton(onClick = { (clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() } ?: urlInput.takeIf { it.isNotBlank() })?.let { urlInput = it; onPasteUrl(it) } }) { Text("Paste", fontWeight = FontWeight.Bold) }
    }
    KlyroActionButton("Import MP4", onNavigateToMp4Importer, icon = Icons.Rounded.VideoLibrary, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp).align(Alignment.CenterHorizontally),
      contentPadding = PaddingValues(top = 18.dp, bottom = 116.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        KlyroBentoCard(containerColor = Color(0xFF17253F), modifier = Modifier.clickable(onClick = onNavigateToDownloader)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.Download, "YouTube Clip Fetcher", tint = Color(0xFF17253F))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("YouTube Clip Fetcher", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text("yt-dlp + FFmpeg ready", color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          KlyroBentoCard(Modifier.weight(1f).clickable(onClick = onNavigateToEditor), containerColor = Color(0xFF38223F)) {
            KlyroOrganicIconBadge(Icons.Rounded.ContentCut, "Local Video Editor", tint = Color(0xFF38223F))
            Spacer(Modifier.height(10.dp))
            Text("Local Video Editor", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("9:16 crop · trim · mute · speed", color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
          }
          KlyroBentoCard(Modifier.weight(1f).clickable(onClick = onNavigateToYouTubePlanner), containerColor = Color(0xFF123C3B)) {
            KlyroOrganicIconBadge(Icons.Rounded.Schedule, "Timestamp Planner", tint = Color(0xFF123C3B))
            Spacer(Modifier.height(10.dp))
            Text("Timestamp Planner", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Plan retention spikes", color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
          }
        }
      }
      item {
        KlyroBentoCard(containerColor = Color(0xFF1D402F), modifier = Modifier.clickable(onClick = onNavigateToMp4Importer)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KlyroOrganicIconBadge(Icons.Rounded.Movie, "Movies KLYRO Library", tint = Color(0xFF1D402F))
            Column(Modifier.weight(1f)) {
              Text("Movies/KLYRO Library", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text("${recentProjects.size} saved clips · live MediaStore list below", color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
      item {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Recent Clips", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
          Text("${recentProjects.size} VIDEOS", style = MaterialTheme.typography.labelSmall, color = LocalKlyroThemeSpec.current.accentVariant)
        }
      }
      if (recentProjects.isEmpty()) {
        item {
          KlyroBentoCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.MovieCreation, null, tint = LocalKlyroThemeSpec.current.accentVariant, modifier = Modifier.size(30.dp))
              Text("No clips saved yet", style = MaterialTheme.typography.titleMedium)
              Text("Videos saved to Movies/KLYRO appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      } else {
        items(recentProjects, key = { it.id }) { project -> RecentProjectCard(project) { onOpenRecentProject(project) } }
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
