package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.content.Intent
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RecentProject
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroButton
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.MaterialTheme.colorScheme.background
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.primaryContainer
import com.example.ui.theme.MaterialTheme.colorScheme.primaryDeep
import com.example.ui.theme.MaterialTheme.colorScheme.primarySoft
import com.example.ui.theme.MaterialTheme.colorScheme.surface
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceElevated
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.background

@Composable
fun HomeScreen(
  recentProjects: List<RecentProject>,
  onNavigateToYouTubePlanner: () -> Unit,
  onNavigateToDownloader: () -> Unit,
  onNavigateToMp4Importer: () -> Unit,
  onNavigateToEditor: () -> Unit,
  onOpenRecentProject: (RecentProject) -> Unit,
  onOpenAppearance: () -> Unit,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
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
  Scaffold(
    containerColor = com.example.ui.theme.LocalKlyroThemeSpec.current.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = { KlyroTopBar(title = "KLYRO", subtitle = "MOBILE VIDEO STUDIO", trailingBadgeText = "KLYRO", onSettings = onOpenAppearance) },
  ) { innerPadding ->
    Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item { StudioHeroCard(onQuickLaunchEditor = onNavigateToEditor) }
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              com.example.ui.components.KlyroSectionHeader(title = "Studio Tools")
              Text("4 WORKFLOWS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primarySoft)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              ToolLaunchCard("YouTube Planner", "Plan & link timestamps", "PLAN", Icons.Rounded.Schedule, MaterialTheme.colorScheme.primary, onNavigateToYouTubePlanner, Modifier.weight(1f).testTag("tool_youtube_planner"))
              ToolLaunchCard("YouTube Downloader", "Download videos & clips", "FETCH", Icons.Rounded.Bolt, MaterialTheme.colorScheme.primarySoft, onNavigateToDownloader, Modifier.weight(1f).testTag("tool_youtube_downloader"))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              ToolLaunchCard("MP4 Importer", "Direct stream ingest", "URL", Icons.Rounded.Link, MaterialTheme.colorScheme.primarySoft, onNavigateToMp4Importer, Modifier.weight(1f).testTag("tool_mp4_importer"))
              ToolLaunchCard("Local Video Editor", "Trim, crop & ratio", "CUT", Icons.Rounded.ContentCut, MaterialTheme.colorScheme.primary, onNavigateToEditor, Modifier.weight(1f).testTag("tool_local_editor"), )
            }
          }
        }
        item {
          Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Recent Downloads", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceElevated, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
              Text("${recentProjects.size} VIDEOS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
          }
        }
        if (recentProjects.isEmpty()) {
          item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
              Column(Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primarySoft, modifier = Modifier.size(30.dp))
                Text("No downloads yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("Videos saved to Movies/KLYRO will appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        } else {
          items(recentProjects, key = { it.id }) { project ->
            RecentProjectCard(project = project, onEdit = { onOpenRecentProject(project) })
          }
        }
      }
    }
  }
}

@Composable
private fun StudioHeroCard(onQuickLaunchEditor: () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.background,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_preview_studio_desk_1797077794683),
        contentDescription = "KLYRO studio desk backdrop",
        contentScale = ContentScale.Crop,
        alpha = 0.28f,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier
            .matchParentSize()
            .background(
              Brush.horizontalGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                  )
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MovieCreation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primarySoft,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "CREATOR PIPELINE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primarySoft,
              )
            }
          }

          Text(
            text = "PLAN → FETCH → CUT",
            fontFamily = KlyroMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Precision mobile cuts in charcoal & violet.",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Plan YouTube segments, stage MP4 streams, and trim/crop for 9:16, 16:9, or 1:1.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          onClick = onQuickLaunchEditor,
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("hero_launch_editor_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCut,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.background,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Open Studio Timeline",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.background,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.background,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ToolLaunchCard(
  title: String,
  subtitle: String,
  tag: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.height(148.dp),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                if (highlighted) {
                  listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), MaterialTheme.colorScheme.surface)
                } else {
                  listOf(MaterialTheme.colorScheme.surfaceElevated.copy(alpha = 0.45f), MaterialTheme.colorScheme.surface)
                }
            )
          )
          .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                Brush.linearGradient(
                  listOf(accentColor.copy(alpha = 0.22f), MaterialTheme.colorScheme.primaryDeep.copy(alpha = 0.12f))
                )
              )
              .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(20.dp),
          )
        }

        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun RecentProjectCard(project: RecentProject, onEdit: () -> Unit) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val uri = Uri.parse(project.id)
  val thumbnailState = produceState<Bitmap?>(initialValue = null, key1 = project.id) {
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
  val thumbnail = thumbnailState.value
  KlyroCard(modifier = Modifier.clip(RoundedCornerShape(20.dp)).testTag("recent_project_${project.id.hashCode()}"), contentPadding = PaddingValues(12.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(112.dp).height(72.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
          if (thumbnail != null) Image(bitmap = thumbnail.asImageBitmap(), contentDescription = project.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
          else Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
          Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f), modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)) {
            Text("%02d:%02d".format(project.durationSeconds / 60, project.durationSeconds % 60), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
          }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(project.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
          Text(project.updatedAt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            MetaTag(project.resolution)
            MetaTag(project.fileSizeLabel)
          }
        }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } }) { Text("Play") }
        TextButton(onClick = onEdit) { Text("Edit in KLYRO") }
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
}

@Composable
private fun MetaTag(label: String) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = MaterialTheme.colorScheme.background.copy(alpha = 0.75f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}
