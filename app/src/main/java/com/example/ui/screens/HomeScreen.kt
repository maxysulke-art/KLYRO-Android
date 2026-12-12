package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RecentProject
import com.example.model.SampleKlyroCatalog
import com.example.ui.components.KlyroStudioCard
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.KlyroOutline
import com.example.ui.theme.KlyroPurple
import com.example.ui.theme.KlyroPurpleSoft
import com.example.ui.theme.KlyroTextMuted
import com.example.ui.theme.KlyroTextPrimary
import com.example.ui.theme.KlyroTextSecondary
import com.example.ui.theme.KlyroVoid

@Composable
fun HomeScreen(
  recentProjects: List<RecentProject>,
  onNavigateToYouTubePlanner: () -> Unit,
  onNavigateToMaglev: () -> Unit,
  onNavigateToMp4Importer: () -> Unit,
  onNavigateToEditor: () -> Unit,
  onOpenRecentProject: (RecentProject) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Scaffold(
    containerColor = colors.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "KLYRO",
        subtitle = "DOWNLOAD. CLIP. CREATE.",
        trailingBadgeText = "STUDIO",
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).widthIn(max = 600.dp)
        .navigationBarsPadding(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(
            text = "YOUR CREATIVE WORKSPACE",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary,
          )
          Text(
            text = "Download. Clip. Create.",
            style = MaterialTheme.typography.displaySmall,
            color = colors.onBackground,
          )
          Text(
            text = "Everything you need to turn videos into something worth sharing.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
          )
          Surface(
            onClick = onNavigateToMaglev,
            modifier = Modifier.fillMaxWidth().testTag("hero_launch_editor_button"),
            shape = RoundedCornerShape(16.dp),
            color = colors.primary,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.onPrimary)
              Spacer(Modifier.width(10.dp))
              Text(
                "Download YouTube Video",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onPrimary,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(Modifier.width(8.dp))
              Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          SectionHeading(title = "Your tools", detail = "FOUR WORKFLOWS")
          ToolRow(
            title = "YouTube Downloader",
            subtitle = "Choose a resolution and save a video",
            icon = Icons.Rounded.Bolt,
            featured = true,
            onClick = onNavigateToMaglev,
            modifier = Modifier.testTag("tool_maglev_downloader"),
          )
          ToolRow(
            title = "Clip Maker",
            subtitle = "Create clips from YouTube timestamps",
            icon = Icons.Rounded.Schedule,
            onClick = onNavigateToYouTubePlanner,
            modifier = Modifier.testTag("tool_youtube_planner"),
          )
          ToolRow(
            title = "Video Cutter",
            subtitle = "Trim and crop videos on your device",
            icon = Icons.Rounded.ContentCut,
            onClick = onNavigateToEditor,
            modifier = Modifier.testTag("tool_local_editor"),
          )
          ToolRow(
            title = "Link Import",
            subtitle = "Bring in a video from a direct MP4 link",
            icon = Icons.Rounded.Link,
            onClick = onNavigateToMp4Importer,
            modifier = Modifier.testTag("tool_mp4_importer"),
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          SectionHeading(title = "Recent projects", detail = null)
          Text(
            text = recentProjects.size.toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
          )
        }
      }

      if (recentProjects.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text("No projects yet", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
              Text(
                "Your recent edits will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(recentProjects, key = { it.id }) { project ->
          RecentProjectCard(project = project, onClick = { onOpenRecentProject(project) })
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun SectionHeading(title: String, detail: String?) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
    if (detail != null) {
      Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun ToolRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  featured: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().height(82.dp),
    shape = RoundedCornerShape(16.dp),
    color = if (featured) colors.primaryContainer.copy(alpha = 0.42f) else colors.surface,
    border = BorderStroke(1.dp, if (featured) colors.primary.copy(alpha = 0.48f) else colors.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
          .background(if (featured) colors.primary.copy(alpha = 0.16f) else colors.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (featured) colors.primary else colors.onSurfaceVariant,
          modifier = Modifier.size(21.dp),
        )
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          title,
          style = MaterialTheme.typography.titleMedium,
          color = colors.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = "Open $title",
        tint = colors.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun RecentProjectCard(
  project: RecentProject,
  onClick: () -> Unit,
) {
  KlyroStudioCard(
    modifier =
      Modifier
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag("recent_project_${project.id}"),
    contentPadding = PaddingValues(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(104.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KlyroVoid),
      ) {
        Image(
          painter = painterResource(id = project.thumbnailRes),
          contentDescription = project.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(Color.Black.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(KlyroVoid.copy(alpha = 0.78f))
                .border(1.dp, KlyroPurple.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = KlyroPurpleSoft,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = KlyroVoid.copy(alpha = 0.85f),
          modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
        ) {
          Text(
            text = SampleKlyroCatalog.formatSeconds(project.durationSeconds),
            style = MaterialTheme.typography.labelSmall,
            color = KlyroTextPrimary,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = project.title,
          style = MaterialTheme.typography.titleMedium,
          color = KlyroTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${project.sourceLabel} • ${project.updatedAt}",
          style = MaterialTheme.typography.bodySmall,
          color = KlyroTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MetaTag(label = project.aspectRatio.label)
          MetaTag(label = project.resolution)
          MetaTag(label = project.fileSizeLabel)
        }
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = "Open project",
        tint = KlyroTextMuted,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun MetaTag(label: String) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = KlyroVoid.copy(alpha = 0.75f),
    border = BorderStroke(1.dp, KlyroOutline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = KlyroTextSecondary,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}
