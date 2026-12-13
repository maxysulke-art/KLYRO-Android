package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier



import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

import com.example.model.SampleKlyroCatalog
import com.example.model.YouTubePlannerState
import com.example.ui.components.KlyroPrimaryButton
import com.example.ui.components.KlyroSecondaryButton
import com.example.ui.components.KlyroStudioCard
import com.example.ui.components.KlyroTextField
import com.example.ui.components.KlyroTopBar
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
  onSendToMaglev: () -> Unit,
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

          Spacer(modifier = Modifier.height(14.dp))

          val sliderStart = parsedStart.coerceIn(0, 3599)
          val sliderEnd = parsedEnd.coerceIn(sliderStart + 1, 3600)
          Column(
            modifier = Modifier.fillMaxWidth().testTag("planner_range_slider"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "SELECT CLIP RANGE",
                style = MaterialTheme.typography.labelSmall,
                color = KlyroTextSecondary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "${formatPlannerTime(sliderEnd - sliderStart)} SELECTED",
                style = MaterialTheme.typography.labelSmall,
                color = KlyroMint,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.weight(1f),
                color = KlyroPurpleContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, KlyroPurple.copy(alpha = 0.28f)),
              ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                  Text("START", style = MaterialTheme.typography.labelSmall, color = KlyroTextSecondary)
                  Text(formatPlannerTime(sliderStart), fontFamily = KlyroMonoFontFamily,
                    style = MaterialTheme.typography.titleMedium, color = KlyroTextPrimary,
                    fontWeight = FontWeight.Bold)
                }
              }
              Surface(
                modifier = Modifier.weight(1f),
                color = KlyroPurpleContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, KlyroPurple.copy(alpha = 0.28f)),
              ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                  Text("END", style = MaterialTheme.typography.labelSmall, color = KlyroTextSecondary)
                  Text(formatPlannerTime(sliderEnd), fontFamily = KlyroMonoFontFamily,
                    style = MaterialTheme.typography.titleMedium, color = KlyroTextPrimary,
                    fontWeight = FontWeight.Bold)
                }
              }
            }
            RangeSlider(
              value = sliderStart.toFloat()..sliderEnd.toFloat(),
              onValueChange = { range ->
                val nextStart = range.start.roundToInt().coerceIn(0, 3599)
                val nextEnd = range.endInclusive.roundToInt().coerceIn(nextStart + 1, 3600)
                onStartChange(formatPlannerTime(nextStart))
                onEndChange(formatPlannerTime(nextEnd))
              },
              valueRange = 0f..3600f,
              steps = 0,
              colors = SliderDefaults.colors(
                thumbColor = KlyroPurpleSoft,
                activeTrackColor = KlyroPurple,
                inactiveTrackColor = KlyroOutline,
                activeTickColor = KlyroPurpleSoft,
                inactiveTickColor = KlyroOutline,
              ),
              modifier = Modifier.fillMaxWidth().testTag("planner_time_range"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("00:00", style = MaterialTheme.typography.labelSmall, color = KlyroTextMuted)
              Text("60:00", style = MaterialTheme.typography.labelSmall, color = KlyroTextMuted)
            }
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
                text = "To Maglev",
                icon = Icons.Rounded.Bolt,
                onClick = onSendToMaglev,
                modifier = Modifier.weight(1f).testTag("send_to_maglev_button"),
              )
            }
          }
        }

      }
    }
  }
}




private fun formatPlannerTime(totalSeconds: Int): String {
  val safeSeconds = totalSeconds.coerceAtLeast(0)
  return "%02d:%02d".format(safeSeconds / 60, safeSeconds % 60)
}
