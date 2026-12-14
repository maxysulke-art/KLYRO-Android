package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DownloadFormat
import com.example.model.DownloaderState
import com.example.model.SampleKlyroCatalog
import com.example.model.TaskProgressStatus
import java.net.HttpURLConnection
import java.net.URL

private val ScreenBackground = Color(0xFF080B0E)
private val CapsuleSurface = Color(0xFF141A20)
private val CapsuleBorder = Color(0xFF1F2832)
private val Mint = Color(0xFF7CE3A0)
private val Ink = Color(0xFF07130C)
private val PrimaryText = Color(0xFFF2F5F8)
private val MutedText = Color(0xFF7E8B99)
private val ErrorText = Color(0xFFFF6B6B)

@Suppress("UNUSED_PARAMETER")
@Composable
fun DownloaderScreen(
  state: DownloaderState,
  onBack: () -> Unit,
  onUrlChange: (String) -> Unit,
  onSelectFormat: (DownloadFormat) -> Unit,
  onLoadInfo: () -> Unit,
  onStartChange: (String) -> Unit,
  onEndChange: (String) -> Unit,
  onStartDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onOpenInEditor: () -> Unit,
) {
  val animatedProgress by animateFloatAsState(state.progress, label = "downloader_progress")
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val thumbnail by androidx.compose.runtime.produceState<Bitmap?>(null, state.thumbnailUrl) {
    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      try {
        val imageUrl = state.thumbnailUrl ?: return@withContext null
        val connection = URL(imageUrl).openConnection() as HttpURLConnection
        try {
          connection.connectTimeout = 350
          connection.readTimeout = 350
          BitmapFactory.decodeStream(connection.inputStream)
        } finally {
          connection.disconnect()
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        null
      }
    }
  }
  val validUrl = state.videoId != null
  val fetching = state.isLoadingInfo

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(ScreenBackground).statusBarsPadding().padding(top = 12.dp),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f).height(52.dp),
          shape = CircleShape,
          color = CapsuleSurface,
          border = BorderStroke(1.dp, CapsuleBorder),
        ) {
          Row(
            modifier = Modifier.padding(start = 8.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(36.dp).background(Mint, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Link, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            BasicTextField(
              value = state.urlInput,
              onValueChange = onUrlChange,
              singleLine = true,
              textStyle = TextStyle(color = PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium),
              cursorBrush = SolidColor(Mint),
              modifier = Modifier.weight(1f).testTag("downloader_url_input"),
              decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                  if (state.urlInput.isEmpty()) {
                    Text("Paste YouTube link...", color = MutedText, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  inner()
                }
              },
            )
            if (state.urlInput.isNotEmpty()) {
              Box(
                modifier = Modifier.size(28.dp).background(CapsuleBorder, CircleShape)
                  .clickable { onUrlChange("") },
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear link", tint = PrimaryText, modifier = Modifier.size(15.dp))
              }
            }
          }
        }
        Surface(
          onClick = {
            clipboard.getText()?.text?.trim()?.takeIf(String::isNotBlank)?.let(onUrlChange)
          },
          modifier = Modifier.size(52.dp),
          shape = CircleShape,
          color = CapsuleSurface,
          border = BorderStroke(1.dp, CapsuleBorder),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste link", tint = Mint, modifier = Modifier.size(20.dp))
          }
        }
      }
      Spacer(Modifier.height(12.dp))
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DownloaderActionPill(
          text = "Download",
          icon = Icons.Rounded.Download,
          enabled = validUrl && state.status != TaskProgressStatus.RUNNING,
          mint = true,
          modifier = Modifier.weight(1f).height(46.dp).testTag("downloader_download_button"),
          onClick = onStartDownload,
        )
        FetchActionPill(
          fetching = fetching,
          enabled = state.urlInput.isNotBlank() && !fetching && state.status != TaskProgressStatus.RUNNING,
          modifier = Modifier.weight(1f).height(46.dp).testTag("downloader_fetch_formats_button"),
          onClick = onLoadInfo,
        )
      }
      if (state.errorMessage != null) {
        Spacer(Modifier.height(8.dp))
        Text(state.errorMessage, color = ErrorText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }

    item {
      AnimatedVisibility(visible = validUrl) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (thumbnail != null) {
            Image(
              bitmap = thumbnail!!.asImageBitmap(),
              contentDescription = "Video thumbnail",
              modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(24.dp)),
              contentScale = ContentScale.Crop,
            )
          }
          if (state.title.isNotBlank()) {
            Text(state.title, color = PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Quality", color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Crossfade(targetState = fetching, label = "quality_loading_transition") { loading ->
          if (loading) {
            val transition = rememberInfiniteTransition(label = "quality_skeleton")
            val alpha by transition.animateFloat(
              initialValue = 0.35f,
              targetValue = 1f,
              animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
              ),
              label = "quality_skeleton_alpha",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              repeat(4) {
                Box(
                  Modifier.width(88.dp).height(40.dp).clip(CircleShape)
                    .background(androidx.compose.ui.graphics.lerp(CapsuleSurface, Color(0xFF202934), alpha)),
                )
              }
            }
          } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(state.formats, key = { it.id }) { format ->
                QualityPill(
                  format = format,
                  selected = state.selectedFormat == format,
                  enabled = state.status != TaskProgressStatus.RUNNING,
                  onClick = { onSelectFormat(format) },
                )
              }
            }
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Clip", color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
          if (state.startTimestamp.isNotBlank() || state.endTimestamp.isNotBlank()) {
            Text(
              "Clear",
              color = Mint,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.clip(CircleShape).clickable {
                onStartChange("")
                onEndChange("")
              }.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StudioTimecodePill(
            label = "START",
            value = state.startTimestamp,
            placeholder = "00:00",
            onValueChange = onStartChange,
            modifier = Modifier.weight(1f).testTag("downloader_start_input"),
          )
          StudioTimecodePill(
            label = "END",
            value = state.endTimestamp,
            placeholder = "00:15",
            onValueChange = onEndChange,
            modifier = Modifier.weight(1f).testTag("downloader_end_input"),
          )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(5, 10, 15, 30).forEach { seconds ->
            Surface(
              onClick = {
                val start = SampleKlyroCatalog.parseTimestampToSeconds(state.startTimestamp) ?: 0
                onEndChange(SampleKlyroCatalog.formatSeconds(start + seconds))
                if (state.startTimestamp.isBlank()) onStartChange("00:00")
              },
              modifier = Modifier.weight(1f).height(38.dp),
              shape = CircleShape,
              color = CapsuleSurface,
              border = BorderStroke(1.dp, CapsuleBorder),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text("+${seconds}s", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
              }
            }
          }
        }
      }
    }

    item {
      AnimatedVisibility(visible = state.status != TaskProgressStatus.IDLE) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
              when (state.status) {
                TaskProgressStatus.RUNNING -> "Downloading"
                TaskProgressStatus.COMPLETED -> "Download complete"
                TaskProgressStatus.CANCELLED -> "Download cancelled"
                TaskProgressStatus.FAILED -> "Download failed"
                TaskProgressStatus.IDLE -> ""
              },
              color = PrimaryText,
              fontWeight = FontWeight.SemiBold,
            )
            Text("${(animatedProgress * 100).toInt()}%", color = Mint, fontWeight = FontWeight.SemiBold)
          }
          LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = Mint,
            trackColor = CapsuleBorder,
          )
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(state.speedLabel, color = MutedText, fontSize = 12.sp)
            Text("ETA ${state.etaLabel}", color = MutedText, fontSize = 12.sp)
          }
          Text(state.downloadedLabel, color = MutedText, fontSize = 12.sp)
          when (state.status) {
            TaskProgressStatus.RUNNING -> DownloaderActionPill(
              text = "Cancel",
              icon = Icons.Rounded.Close,
              enabled = true,
              mint = false,
              modifier = Modifier.fillMaxWidth(),
              onClick = onCancelDownload,
            )
            TaskProgressStatus.COMPLETED -> {
              if (state.selectedFormat?.isAudioOnly != true) {
                DownloaderActionPill(
                  text = "Open in Editor",
                  icon = Icons.Rounded.ContentCut,
                  enabled = true,
                  mint = false,
                  modifier = Modifier.fillMaxWidth(),
                  onClick = onOpenInEditor,
                )
              }
              DownloaderActionPill(
                text = "Share",
                icon = Icons.Rounded.Share,
                enabled = state.downloadedUri != null,
                mint = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                  state.downloadedUri?.let { raw ->
                    val send = Intent(Intent.ACTION_SEND).apply {
                      type = if (state.selectedFormat?.isAudioOnly == true) "audio/mp4" else "video/mp4"
                      putExtra(Intent.EXTRA_STREAM, Uri.parse(raw))
                      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Share with")) }
                  }
                },
              )
            }
            else -> Unit
          }
        }
      }
    }
  }
}

@Composable
private fun DownloaderActionPill(
  text: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  enabled: Boolean,
  mint: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val background = when {
    mint && enabled -> Mint
    mint -> CapsuleSurface
    else -> CapsuleSurface
  }
  val foreground = when {
    mint && enabled -> Ink
    mint -> MutedText
    else -> PrimaryText
  }
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = background,
    contentColor = foreground,
    border = if (mint && !enabled || !mint) BorderStroke(1.dp, CapsuleBorder) else null,
    modifier = modifier.height(46.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(7.dp))
      Text(text, color = foreground, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
  }
}

@Composable
private fun FetchActionPill(
  fetching: Boolean,
  enabled: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = CapsuleSurface,
    border = BorderStroke(1.dp, CapsuleBorder),
    modifier = modifier.height(46.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (fetching) {
        CircularProgressIndicator(color = Mint, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
      } else {
        Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = Mint, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.width(7.dp))
      Text("Fetch", color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
  }
}

@Composable
private fun QualityPill(
  format: DownloadFormat,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = if (selected) Mint else CapsuleSurface,
    contentColor = if (selected) Ink else PrimaryText,
    border = if (selected) null else BorderStroke(1.dp, CapsuleBorder),
    modifier = Modifier.height(40.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (selected) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = Ink, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
      }
      Text(
        "${format.label} • ${format.estimatedSize}",
        color = if (selected) Ink else PrimaryText,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun StudioTimecodePill(
  label: String,
  value: String,
  placeholder: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val interaction = remember { MutableInteractionSource() }
  val focused by interaction.collectIsFocusedAsState()
  Surface(
    modifier = modifier.height(46.dp),
    shape = CircleShape,
    color = CapsuleSurface,
    border = BorderStroke(1.dp, if (focused) Mint else CapsuleBorder),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(label, color = MutedText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
      BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        interactionSource = interaction,
        cursorBrush = SolidColor(Mint),
        textStyle = TextStyle(
          color = PrimaryText,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          fontFeatureSettings = "tnum",
        ),
        modifier = Modifier.weight(1f),
        decorationBox = { inner ->
          Box(contentAlignment = Alignment.CenterStart) {
            if (value.isBlank()) {
              Text(placeholder, color = MutedText, fontSize = 15.sp, maxLines = 1)
            }
            inner()
          }
        },
      )
    }
  }
}
