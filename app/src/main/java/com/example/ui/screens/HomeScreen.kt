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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RecentProject
import com.example.model.SampleKlyroCatalog
import com.example.ui.components.KlyroStudioCard
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.theme.KlyroCharcoal
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.KlyroOutline
import com.example.ui.theme.KlyroPurple
import com.example.ui.theme.KlyroPurpleContainer
import com.example.ui.theme.KlyroPurpleDeep
import com.example.ui.theme.KlyroPurpleSoft
import com.example.ui.theme.KlyroSurface
import com.example.ui.theme.KlyroSurfaceElevated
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
  Scaffold(
    containerColor = KlyroVoid,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "KLYRO",
        subtitle = "MOBILE VIDEO STUDIO",
        trailingBadgeText = "PROTOTYPE",
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
          StudioHeroCard(onQuickLaunchDownloader = onNavigateToMaglev)
        }

        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Create with KLYRO",
                style = MaterialTheme.typography.titleLarge,
                color = KlyroTextPrimary,
              )
              Text(
                text = "VIDEO TOOLS",
                style = MaterialTheme.typography.labelSmall,
                color = KlyroPurpleSoft,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ToolLaunchCard(
                title = "Clip Maker",
                subtitle = "Create clips from YouTube videos",
                tag = "CLIP",
                icon = Icons.Rounded.Schedule,
                accentColor = KlyroPurple,\n                highlighted = true,
                onClick = onNavigateToYouTubePlanner,
                modifier = Modifier.weight(1f).testTag("tool_youtube_planner"),
              )
              ToolLaunchCard(
                title = "YouTube Downloader",
                subtitle = "Download videos in your chosen quality",
                tag = "DOWNLOAD",
                icon = Icons.Rounded.Bolt,
                accentColor = KlyroPurpleSoft,
                onClick = onNavigateToMaglev,
                modifier = Modifier.weight(1f).testTag("tool_maglev_downloader"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ToolLaunchCard(
                title = "Link Import",
                subtitle = "Import a video from an MP4 link",
                tag = "URL",
                icon = Icons.Rounded.Link,
                accentColor = KlyroPurpleSoft,
                onClick = onNavigateToMp4Importer,
                modifier = Modifier.weight(1f).testTag("tool_mp4_importer"),
              )
              ToolLaunchCard(
                title = "Video Cutter",
                subtitle = "Trim and crop videos on your phone",
                tag = "CUT",
                icon = Icons.Rounded.ContentCut,
                accentColor = KlyroPurple,
                highlighted = true,
                onClick = onNavigateToEditor,
                modifier = Modifier.weight(1f).testTag("tool_local_editor"),
              )
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Recent Projects",
              style = MaterialTheme.typography.titleLarge,
              color = KlyroTextPrimary,
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = KlyroSurfaceElevated,
              border = BorderStroke(1.dp, KlyroOutline),
            ) {
              Text(
                text = "${recentProjects.size} SAMPLE CLIPS",
                style = MaterialTheme.typography.labelSmall,
                color = KlyroTextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        items(recentProjects, key = { it.id }) { project ->
          RecentProjectCard(
            project = project,
            onClick = { onOpenRecentProject(project) },
          )
        }

        item {
          PrototypeNoticeBanner(
            text = stringResource(R.string.prototype_notice),
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun StudioHeroCard(onQuickLaunchDownloader: () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = KlyroCharcoal,
    border = BorderStroke(1.dp, KlyroPurple.copy(alpha = 0.42f)),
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
                    KlyroVoid.copy(alpha = 0.94f),
                    KlyroPurpleContainer.copy(alpha = 0.72f),
                    KlyroVoid.copy(alpha = 0.85f),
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
            color = KlyroPurple.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, KlyroPurple.copy(alpha = 0.45f)),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MovieCreation,
                contentDescription = null,
                tint = KlyroPurpleSoft,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "YOUTUBE VIDEO DOWNLOAD",
                style = MaterialTheme.typography.labelSmall,
                color = KlyroPurpleSoft,
              )
            }
          }

          Text(
            text = "DOWNLOAD → CLIP → EXPORT",
            fontFamily = KlyroMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = KlyroTextMuted,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Your videos. Your clips. Your way.",
            style = MaterialTheme.typography.headlineSmall,
            color = KlyroTextPrimary,
          )
          Text(
            text = "Download YouTube videos, create short clips, and export them in your preferred quality.",
            style = MaterialTheme.typography.bodyMedium,
            color = KlyroTextSecondary,
          )
        }

        Surface(
          onClick = onQuickLaunchDownloader,
          shape = RoundedCornerShape(14.dp),
          color = KlyroPurple,
          modifier = Modifier.testTag("hero_launch_editor_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = null,
              tint = KlyroVoid,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Download YouTube Video",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = KlyroVoid,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              tint = KlyroVoid,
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
    color = KlyroSurface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (highlighted) KlyroPurple.copy(alpha = 0.55f) else KlyroOutline,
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
                  listOf(KlyroPurpleContainer.copy(alpha = 0.5f), KlyroSurface)
                } else {
                  listOf(KlyroSurfaceElevated.copy(alpha = 0.45f), KlyroSurface)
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
                  listOf(accentColor.copy(alpha = 0.22f), KlyroPurpleDeep.copy(alpha = 0.12f))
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
          color = KlyroVoid.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, KlyroOutline),
        ) {
          Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = KlyroTextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = KlyroTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = KlyroTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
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
