package com.example.ui.screens

import com.example.ui.theme.LocalKlyroThemeSpec

import android.net.Uri
import android.graphics.Matrix
import android.view.TextureView
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.model.AspectRatioOption
import com.example.model.LocalEditorState
import com.example.model.SampleKlyroCatalog
import com.example.ui.components.KlyroActionButton
import com.example.ui.components.KlyroBentoCard
import com.example.ui.components.KlyroOrganicIconBadge
import com.example.ui.components.KlyroQuickTogglePill
import com.example.ui.components.KlyroButton
import com.example.ui.components.KlyroCard
import com.example.ui.components.KlyroTopBar
import com.example.ui.theme.KlyroMonoFontFamily

object EditorExportOptions {
  @Volatile var muteAudio: Boolean = false
  @Volatile var playbackSpeed: Float = 1f
  @Volatile var verticalCrop: Boolean = true
  @Volatile var lastExportUri: String? = null
}

@Composable
fun LocalVideoEditorScreen(
  state: LocalEditorState,
  onBack: () -> Unit,
  onDeviceVideoPicked: (uriString: String, displayName: String?) -> Unit,
  onTogglePlayback: () -> Unit,
  onPlaybackPositionChange: (Long) -> Unit,
  onTrimChange: (start: Float, end: Float) -> Unit,
  onAspectRatioChange: (AspectRatioOption) -> Unit,
  onCropZoomChange: (Float) -> Unit,
  onCropOffsetChange: (Float, Float) -> Unit,
  onResetCrop: () -> Unit,
  onToggleRuleOfThirds: () -> Unit,
  onExport: () -> Unit,
  defaultMuteAudio: Boolean = false,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val videoUri = state.pickedVideoUri
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Trim, 1 = Crop, 2 = Ratio
  var muteAudio by remember(state.pickedVideoUri, defaultMuteAudio) { mutableStateOf(defaultMuteAudio) }
  var playbackSpeed by remember { mutableFloatStateOf(1f) }
  var verticalCrop by remember { mutableStateOf(true) }
  val exoPlayer = remember(videoUri) {
    ExoPlayer.Builder(context).build().apply {
      repeatMode = Player.REPEAT_MODE_ONE
      playWhenReady = true
    }
  }
  val attachedTextureView = remember(exoPlayer) { arrayOfNulls<TextureView>(1) }
  val inMs = (state.trimStartSeconds * 1000f).toLong().coerceAtLeast(0L)
  val outMs = (state.trimEndSeconds * 1000f).toLong().coerceAtLeast(0L)

  LaunchedEffect(exoPlayer, videoUri) {
    if (!videoUri.isNullOrBlank()) {
      exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(videoUri)))
      exoPlayer.prepare()
    }
  }
  DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
      override fun onVideoSizeChanged(videoSize: VideoSize) {
        attachedTextureView[0]?.let { applyCenterCrop(it, videoSize.width, videoSize.height) }
      }
    }
    exoPlayer.addListener(listener)
    onDispose {
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }
  DisposableEffect(lifecycleOwner, exoPlayer, state.isPlaying) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_STOP -> exoPlayer.pause()
        Lifecycle.Event.ON_START -> if (state.isPlaying) exoPlayer.play()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
  LaunchedEffect(exoPlayer, inMs) {
    exoPlayer.seekTo(inMs)
  }
  LaunchedEffect(exoPlayer, state.isPlaying) {
    if (state.isPlaying) exoPlayer.play() else exoPlayer.pause()
  }
  LaunchedEffect(exoPlayer, muteAudio) {
    exoPlayer.volume = if (muteAudio) 0f else 1f
  }
  LaunchedEffect(exoPlayer, state.isPlaying, inMs, outMs) {
    while (isActive && state.isPlaying) {
      val positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      onPlaybackPositionChange(positionMs)
      if (outMs > inMs && positionMs >= outMs) exoPlayer.seekTo(inMs)
      delay(60L)
    }
    if (!state.isPlaying) onPlaybackPositionChange(exoPlayer.currentPosition.coerceAtLeast(0L))
  }

  val videoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          val displayName = resolveFileName(context, uri)
          onDeviceVideoPicked(uri.toString(), displayName)
        }
      },
    )

  val trimmedDuration = (state.trimEndSeconds - state.trimStartSeconds).toInt().coerceAtLeast(1)

  Scaffold(
    containerColor = com.example.ui.theme.LocalKlyroThemeSpec.current.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      KlyroTopBar(
        title = "Local Video Editor",
        subtitle = "TIMELINE & GEOMETRY",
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
            .padding(horizontal = 16.dp, vertical = 10.dp).padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Source & Import Bar
        KlyroCard(contentPadding = PaddingValues(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = state.clipTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = state.sourceDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            KlyroButton(
              outlined = true,
              text = "Import Video",
              icon = Icons.Rounded.VideoLibrary,
              onClick = {
                videoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
              },
              modifier = Modifier.testTag("editor_import_device_button"),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

        }

        if (state.pickedVideoUri.isNullOrBlank()) {
          KlyroBentoCard {
            KlyroOrganicIconBadge(Icons.Rounded.VideoLibrary, "Select a video", size = 54.dp)
            Spacer(Modifier.height(12.dp))
            Text("Start with a video", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text("Choose a clip from your device to open the editing canvas.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            KlyroActionButton(text = "Select Video from Device", icon = Icons.Rounded.VideoLibrary, onClick = {
              videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            })
          }
        } else {
        // Video Preview Viewport with Live Aspect Ratio & Crop Geometry
        KlyroCard(contentPadding = PaddingValues(12.dp)) {
          val viewportRatio = state.aspectRatio.ratio ?: (16f / 9f)
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxHeight()
                  .aspectRatio(viewportRatio, matchHeightConstraintsFirst = viewportRatio < 1.3f)
                  .clip(RoundedCornerShape(10.dp))
                  .clipToBounds()
                  .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                  .clickable(onClick = onTogglePlayback)
                  .testTag("editor_video_preview"),
            ) {
              AndroidView(
                factory = { ctx ->
                  TextureView(ctx).also { textureView ->
                    attachedTextureView[0] = textureView
                    textureView.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                      val videoSize = exoPlayer.videoSize
                      applyCenterCrop(view as TextureView, videoSize.width, videoSize.height)
                    }
                    exoPlayer.setVideoTextureView(textureView)
                  }
                },
                update = { textureView ->
                  if (attachedTextureView[0] !== textureView) {
                    attachedTextureView[0] = textureView
                    exoPlayer.setVideoTextureView(textureView)
                  }
                  val videoSize = exoPlayer.videoSize
                  applyCenterCrop(textureView, videoSize.width, videoSize.height)
                },
                modifier = Modifier.fillMaxSize().graphicsLayer {
                  scaleX = state.cropZoom
                  scaleY = state.cropZoom
                  translationX = state.cropOffsetX * (size.width * 0.25f)
                  translationY = state.cropOffsetY * (size.height * 0.25f)
                },
              )

              if (state.showRuleOfThirds) {
                val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                  val w = size.width
                  val h = size.height
                  drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.dp.toPx())
                  drawLine(gridColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1.dp.toPx())
                  drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.dp.toPx())
                  drawLine(gridColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1.dp.toPx())
                }
              }

              Box(
                modifier =
                  Modifier
                    .size(48.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                    .border(1.dp, LocalKlyroThemeSpec.current.accentVariant.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector =
                    if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                  contentDescription = if (state.isPlaying) "Pause preview" else "Play preview",
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(26.dp),
                )
              }
            }

            // Top Left Aspect Badge
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            ) {
              Text(
                text = "${state.aspectRatio.label} • ${"%.2fx".format(state.cropZoom)}",
                style = MaterialTheme.typography.labelSmall,
                color = LocalKlyroThemeSpec.current.accentVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }

            // Top Right Grid Toggle
            IconButton(
              onClick = onToggleRuleOfThirds,
              modifier =
                Modifier
                  .align(Alignment.TopEnd)
                  .padding(4.dp)
                  .size(48.dp)
                  .testTag("editor_grid_toggle"),
            ) {
              Icon(
                imageVector = Icons.Rounded.GridOn,
                contentDescription = "Toggle framing grid",
                tint = if (state.showRuleOfThirds) LocalKlyroThemeSpec.current.accentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }

            // Bottom Timecode Strip
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
              modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
            ) {
              Text(
                text =
                  "${SampleKlyroCatalog.formatSeconds(state.playheadSeconds.toInt())} / ${SampleKlyroCatalog.formatSeconds(state.totalDurationSeconds)}",
                fontFamily = KlyroMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        // Studio Tool Tabs: Trim | Crop | Aspect Ratio
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          EditorToolTab(
            label = "Trim",
            icon = Icons.Rounded.ContentCut,
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            modifier = Modifier.weight(1f).testTag("editor_tab_trim"),
          )
          EditorToolTab(
            label = "Crop",
            icon = Icons.Rounded.Crop,
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            modifier = Modifier.weight(1f).testTag("editor_tab_crop"),
          )
          EditorToolTab(
            label = "Ratio",
            icon = Icons.Rounded.AspectRatio,
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            modifier = Modifier.weight(1f).testTag("editor_tab_ratio"),
          )
        }

        // Active Tool Panel
        when (selectedTab) {
          0 -> {
            KlyroCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Trim Timeline",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                  Text(
                    text = "OUT ${trimmedDuration}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalKlyroThemeSpec.current.accentVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              // Visual Filmstrip Bar
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
              ) {
                Row(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  repeat(14) { idx ->
                    Box(
                      modifier =
                        Modifier
                          .weight(1f)
                          .height(22.dp)
                          .clip(RoundedCornerShape(4.dp))
                          .background(
                            Brush.verticalGradient(
                              listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + (idx % 3) * 0.08f),
                                LocalKlyroThemeSpec.current.elevatedSurface,
                              )
                            )
                          )
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              RangeSlider(
                value = state.trimStartSeconds..state.trimEndSeconds,
                onValueChange = { range -> onTrimChange(range.start, range.endInclusive) },
                valueRange = 0f..state.totalDurationSeconds.toFloat(),
                colors =
                  SliderDefaults.colors(
                    thumbColor = LocalKlyroThemeSpec.current.accentVariant,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = LocalKlyroThemeSpec.current.elevatedSurface,
                  ),
                modifier = Modifier.testTag("editor_trim_slider"),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                TimeReadout(
                  label = "IN",
                  value = SampleKlyroCatalog.formatSeconds(state.trimStartSeconds.toInt()),
                )
                TimeReadout(
                  label = "DURATION",
                  value = "${trimmedDuration}s",
                  accent = true,
                )
                TimeReadout(
                  label = "OUT",
                  value = SampleKlyroCatalog.formatSeconds(state.trimEndSeconds.toInt()),
                )
              }
            }
          }

          1 -> {
            KlyroCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Crop & Framing",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                  onClick = onResetCrop,
                  shape = RoundedCornerShape(50),
                  color = LocalKlyroThemeSpec.current.elevatedSurface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.testTag("editor_reset_crop_button"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = "Reset crop",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Reset",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              CropSliderRow(
                label = "Scale / Zoom",
                valueLabel = "%.2fx".format(state.cropZoom),
                value = state.cropZoom,
                valueRange = 1.0f..2.5f,
                onValueChange = onCropZoomChange,
              )
              CropSliderRow(
                label = "Horizontal Pan",
                valueLabel = "${(state.cropOffsetX * 100).toInt()}%",
                value = state.cropOffsetX,
                valueRange = -1f..1f,
                onValueChange = { x -> onCropOffsetChange(x, state.cropOffsetY) },
              )
              CropSliderRow(
                label = "Vertical Pan",
                valueLabel = "${(state.cropOffsetY * 100).toInt()}%",
                value = state.cropOffsetY,
                valueRange = -1f..1f,
                onValueChange = { y -> onCropOffsetChange(state.cropOffsetX, y) },
              )
            }
          }

          2 -> {
            KlyroCard {
              Text(
                text = "Aspect Ratio",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AspectRatioOption.entries.forEach { option ->
                  val selected = state.aspectRatio == option
                  Surface(
                    onClick = { onAspectRatioChange(option) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
                    border =
                      BorderStroke(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                      ),
                    modifier =
                      Modifier
                        .weight(1f)
                        .height(74.dp)
                        .testTag("aspect_ratio_${option.name}"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxSize().padding(8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) LocalKlyroThemeSpec.current.accentVariant else MaterialTheme.colorScheme.onSurface,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = option.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
              Spacer(modifier = Modifier.height(12.dp))
              Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("9:16 fill mode", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(if (verticalCrop) "Crop" else "Pad", color = LocalKlyroThemeSpec.current.accentVariant, style = MaterialTheme.typography.labelMedium)
                  com.example.ui.components.KlyroSwitch(checked = verticalCrop, onCheckedChange = { verticalCrop = it })
                }
              }
              Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Remove audio", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                com.example.ui.components.KlyroSwitch(checked = muteAudio, onCheckedChange = { muteAudio = it })
              }
              Text("Playback speed: %.2fx".format(playbackSpeed), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
              Slider(value = playbackSpeed, onValueChange = { playbackSpeed = it }, valueRange = 0.5f..2f, steps = 5)
            }
          }
        }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
              KlyroQuickTogglePill("9:16 Vertical Crop", Icons.Rounded.Crop, verticalCrop, { verticalCrop = it })
            }
            Column(Modifier.weight(1f)) {
              KlyroQuickTogglePill("Mute Audio", Icons.Rounded.ContentCut, muteAudio, { muteAudio = it })
            }
          }
          KlyroQuickTogglePill("Playback speed", Icons.Rounded.PlayArrow, playbackSpeed != 1f, { playbackSpeed = if (it) 1.25f else 1f })
        }

        // Export CTA
        KlyroActionButton(
          text = "Export to Movies/KLYRO",
          icon = Icons.Rounded.FileUpload,
          enabled = !state.pickedVideoUri.isNullOrBlank(),
          onClick = {
            EditorExportOptions.muteAudio = muteAudio
            EditorExportOptions.playbackSpeed = playbackSpeed
            EditorExportOptions.verticalCrop = verticalCrop
            onExport()
          },
          modifier = Modifier.testTag("editor_export_button"),
        )

      }
    }
  }
}

@Composable
private fun EditorToolTab(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else LocalKlyroThemeSpec.current.elevatedSurface,
    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
    modifier = modifier.height(48.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) LocalKlyroThemeSpec.current.accentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) LocalKlyroThemeSpec.current.accentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun TimeReadout(label: String, value: String, accent: Boolean = false) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      fontFamily = KlyroMonoFontFamily,
      style = MaterialTheme.typography.titleSmall,
      color = if (accent) LocalKlyroThemeSpec.current.accentVariant else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun CropSliderRow(
  label: String,
  valueLabel: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = valueLabel,
        fontFamily = KlyroMonoFontFamily,
        style = MaterialTheme.typography.labelMedium,
        color = LocalKlyroThemeSpec.current.accentVariant,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = LocalKlyroThemeSpec.current.accentVariant,
          activeTrackColor = MaterialTheme.colorScheme.primary,
          inactiveTrackColor = LocalKlyroThemeSpec.current.elevatedSurface,
        ),
    )
  }
}

private fun applyCenterCrop(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
  val viewWidth = textureView.width
  val viewHeight = textureView.height
  if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
  val scale = maxOf(viewWidth.toFloat() / videoWidth, viewHeight.toFloat() / videoHeight)
  val scaledWidth = videoWidth * scale
  val scaledHeight = videoHeight * scale
  val transform = Matrix().apply {
    setScale(scale, scale)
    postTranslate((viewWidth - scaledWidth) / 2f, (viewHeight - scaledHeight) / 2f)
  }
  textureView.setTransform(transform)
}

private fun resolveFileName(context: android.content.Context, uri: Uri): String? {
  return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else {
            null
          }
        }
    }
    .getOrNull()
}
