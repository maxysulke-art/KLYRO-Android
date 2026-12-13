package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SampleKlyroCatalog
import com.example.model.YouTubePlannerState
import com.example.ui.components.KlyroPrimaryButton
import com.example.ui.components.KlyroSecondaryButton
import com.example.ui.components.KlyroStudioCard
import com.example.ui.components.KlyroTextField
import com.example.ui.components.KlyroTopBar
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.theme.KlyroCoral
import com.example.ui.theme.KlyroCoralContainer
import com.example.ui.theme.KlyroMint
import com.example.ui.theme.KlyroMonoFontFamily
import com.example.ui.theme.KlyroOutline
import com.example.ui.theme.KlyroPurple
import com.example.ui.theme.KlyroPurpleContainer
import com.example.ui.theme.KlyroPurpleSoft
import com.example.ui.theme.KlyroSurfaceElevated
import com.example.ui.theme.KlyroTextMuted
import com.example.ui.theme.KlyroTextPrimary
import com.example.ui.theme.KlyroTextSecondary
import com.example.ui.theme.KlyroVoid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubePlannerScreen(
  state: YouTubePlannerState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onStartChange: (String) -> Unit,
  onEndChange: (String) -> Unit,
  onApplyPreset: (url: String, start: String, end: String, title: String) -> Unit,
  onGenerateClipLink: () -> Unit,
  onTogglePlayback: () -> Unit,
  onSendToDownloader: () -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  var copiedLink by remember(state.generatedClipLink) { mutableStateOf(false) }

  val parsedStart = SampleKlyroCatalog.parseTimestampToSeconds(state.startTimestamp) ?: 0
  val parsedEnd = SampleKlyroCatalog.parseTimestampToSeconds(state.endTimestamp) ?: 0
  val validDuration = (parsedEnd - parsedStart).takeIf { it > 0 }

  Scaffold(
    containerColor = KlyroVoid,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "YouTube Planner",
        subtitle = "CLIP RANGE PLANNER",
        onBack = onBack,
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Video Preview Area
        KlyroStudioCard(contentPadding = PaddingValues(12.dp)) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(KlyroVoid)
                .clickable(onClick = onTogglePlayback)
                .testTag("planner_video_preview"),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_preview_cyber_city_1797077794857),
              contentDescription = "YouTube clip preview frame",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors =
                        listOf(
                          KlyroVoid.copy(alpha = 0.4f),
                          Color.Transparent,
                          KlyroVoid.copy(alpha = 0.88f),
                        )
                    )
                  )
            )

            // Top Preview Pills
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = KlyroVoid.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, KlyroPurple.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = if (state.isPreviewPlaying) "SIMULATING CLIP" else "PREVIEW FRAME",
                  style = MaterialTheme.typography.labelSmall,
                  color = KlyroPurpleSoft,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = KlyroVoid.copy(alpha = 0.82f),
              ) {
                Text(
                  text =
                    validDuration?.let { "${state.startTimestamp} → ${state.endTimestamp}" }
                      ?: "--:--",
                  style = MaterialTheme.typography.labelSmall,
                  color = KlyroTextPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }

            // Center Play/Pause Button
            Box(
              modifier =
                Modifier
                  .size(54.dp)
                  .align(Alignment.Center)
                  .clip(CircleShape)
                  .background(KlyroVoid.copy(alpha = 0.78f))
                  .border(1.5.dp, KlyroPurple, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  if (state.isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPreviewPlaying) "Pause preview" else "Play preview",
                tint = KlyroTextPrimary,
                modifier = Modifier.size(28.dp),
              )
            }

            // Bottom Title + Simulated Segment Track
            Column(
              modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = state.previewTitle,
                style = MaterialTheme.typography.titleMedium,
                color = KlyroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              // Simulated Timeline Bar with Highlighted Clip Segment
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f)),
              ) {
                val totalRef = 252f
                val startFrac = (parsedStart / totalRef).coerceIn(0f, 0.9f)
                val endFrac = (parsedEnd / totalRef).coerceIn(startFrac + 0.05f, 1f)
                Row(modifier = Modifier.fillMaxSize()) {
                  if (startFrac > 0f) {
                    Spacer(modifier = Modifier.weight(startFrac))
                  }
                  Box(
                    modifier =
                      Modifier
                        .weight((endFrac - startFrac).coerceAtLeast(0.05f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(KlyroPurple)
                  )
                  val tail = (1f - endFrac).coerceAtLeast(0.001f)
                  Spacer(modifier = Modifier.weight(tail))
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = state.previewChannel,
              style = MaterialTheme.typography.bodySmall,
              color = KlyroTextSecondary,
            )
            Text(
              text = validDuration?.let { "CLIP ${it}s" } ?: "CHECK RANGE",
              style = MaterialTheme.typography.labelSmall,
              color = if (validDuration != null) KlyroMint else KlyroCoral,
            )
          }
        }

        // Source URL & Timestamp Controls
        KlyroStudioCard {
          Text(
            text = "Clip Coordinates",
            style = MaterialTheme.typography.titleMedium,
            color = KlyroTextPrimary,
          )
          Spacer(modifier = Modifier.height(12.dp))

          KlyroTextField(
            value = state.urlInput,
            onValueChange = onUrlChange,
            label = "YouTube URL",
            placeholder = "https://www.youtube.com/watch?v=...",
            leadingIcon = Icons.Rounded.Link,
            isMonospace = true,
            trailingContent = {
              if (state.urlInput.isNotEmpty()) {
                IconButton(onClick = { onUrlChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Clear URL",
                    tint = KlyroTextMuted,
                  )
                }
              }
            },
            modifier = Modifier.testTag("planner_url_input"),
          )

          Spacer(modifier = Modifier.height(10.dp))

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SamplePresetChip(
              label = "Shinjuku 4K",
              onClick = {
                onApplyPreset(
                  "https://www.youtube.com/watch?v=klyroShinjuku4K",
                  "00:18",
                  "00:54",
                  "Shinjuku Rain Walk — 4K HDR Street Session",
                )
              },
            )
            SamplePresetChip(
              label = "Alpine Drone",
              onClick = {
                onApplyPreset(
                  "https://youtu.be/klyroAlpine8K",
                  "01:05",
                  "01:42",
                  "Dolomites Twilight Peaks — Aerial Reel",
                )
              },
            )
            SamplePresetChip(
              label = "Studio Camera",
              onClick = {
                onApplyPreset(
                  "https://www.youtube.com/watch?v=klyroRigSetup",
                  "00:32",
                  "00:48",
                  "Cinema Rig Breakdown — Lighting Setup",
                )
              },
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            KlyroTextField(
              value = state.startTimestamp,
              onValueChange = onStartChange,
              label = "Start (mm:ss)",
              placeholder = "00:18",
              leadingIcon = Icons.Rounded.Schedule,
              isMonospace = true,
              modifier = Modifier.weight(1f).testTag("planner_start_input"),
            )
            KlyroTextField(
              value = state.endTimestamp,
              onValueChange = onEndChange,
              label = "End (mm:ss)",
              placeholder = "00:54",
              leadingIcon = Icons.Rounded.Schedule,
              isMonospace = true,
              modifier = Modifier.weight(1f).testTag("planner_end_input"),
            )
          }

          if (state.errorMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = KlyroCoralContainer,
              border = BorderStroke(1.dp, KlyroCoral.copy(alpha = 0.45f)),
            ) {
              Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = KlyroCoral,
                modifier = Modifier.fillMaxWidth().padding(10.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          KlyroPrimaryButton(
            text = "Generate clip link",
            icon = Icons.Rounded.Link,
            onClick = {
              copiedLink = false
              onGenerateClipLink()
            },
            modifier = Modifier.testTag("generate_clip_link_button"),
          )
        }

        AnimatedVisibility(visible = state.generatedClipLink != null) {
          val link = state.generatedClipLink.orEmpty()
          KlyroStudioCard(highlighted = true) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Planned Clip Link Ready",
                style = MaterialTheme.typography.titleMedium,
                color = KlyroPurpleSoft,
              )
              Text(
                text = validDuration?.let { "${it}s SEGMENT" } ?: "CLIP",
                style = MaterialTheme.typography.labelSmall,
                color = KlyroMint,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = KlyroVoid,
              border = BorderStroke(1.dp, KlyroOutline),
            ) {
              Text(
                text = link,
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = KlyroTextPrimary,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KlyroSecondaryButton(
                text = if (copiedLink) "Copied" else "Copy Link",
                icon = if (copiedLink) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                onClick = {
                  clipboardManager.setText(AnnotatedString(link))
                  copiedLink = true
                },
                modifier = Modifier.weight(1f).testTag("copy_clip_link_button"),
              )
              KlyroSecondaryButton(
                text = "To Downloader",
                icon = Icons.Rounded.Bolt,
                onClick = onSendToDownloader,
                modifier = Modifier.weight(1f).testTag("send_to_downloader_button"),
              )
            }
          }
        }

        PrototypeNoticeBanner(
          text = "Preview planner generates timestamped clip URLs locally. Live YouTube stream playback requires native player integration.",
        )
      }
    }
  }
}

@Composable
private fun SamplePresetChip(label: String, onClick: () -> Unit) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = KlyroSurfaceElevated,
    border = BorderStroke(1.dp, KlyroOutline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = KlyroTextSecondary,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
  }
}
