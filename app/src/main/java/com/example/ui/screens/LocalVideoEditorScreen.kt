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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.consume
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.sp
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
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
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
  var showMoreTools by remember { mutableStateOf(false) }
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
  DisposableEffect(exoPlayer, verticalCrop, state.cropOffsetX) {
    val listener = object : Player.Listener {
      override fun onVideoSizeChanged(videoSize: VideoSize) {
        attachedTextureView[0]?.let { applyCenterCrop(it, videoSize.width, videoSize.height, verticalCrop, state.cropOffsetX) }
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
        Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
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
    topBar = {},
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
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp).padding(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          Modifier.fillMaxWidth().height(44.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(onClick = onBack, shape = CircleShape, color = Color(0xFF141A20),
            border = BorderStroke(1.dp, Color(0xFF222B36)), modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFFF2F5F8))
            }
          }
          Surface(shape = CircleShape, color = Color(0xFF141A20), border = BorderStroke(1.dp, Color(0xFF222B36)),
            modifier = Modifier.weight(1f).height(44.dp)) {
            Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = LocalKlyroThemeSpec.current.accent, modifier = Modifier.size(20.dp))
              Text(state.clipTitle, modifier = Modifier.weight(1f).padding(horizontal = 9.dp), color = Color(0xFFF2F5F8),
                fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              IconButton(onClick = {
                videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
              }, modifier = Modifier.size(36.dp).testTag("editor_import_device_button")) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = "Import video", tint = Color(0xFFF2F5F8), modifier = Modifier.size(18.dp))
              }
            }
          }
          Surface(onClick = {
            EditorExportOptions.muteAudio = muteAudio
            EditorExportOptions.playbackSpeed = playbackSpeed
            EditorExportOptions.verticalCrop = verticalCrop
            onExport()
          }, shape = CircleShape, color = LocalKlyroThemeSpec.current.accent, modifier = Modifier.height(44.dp)) {
            Row(Modifier.padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
              Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = LocalKlyroThemeSpec.current.onAccentInk, modifier = Modifier.size(17.dp))
              Text("Export", color = LocalKlyroThemeSpec.current.onAccentInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
          }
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
                .height(390.dp)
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
                  .pointerInput(state.aspectRatio, verticalCrop, state.cropOffsetX) {
                    detectHorizontalDragGestures { change, dragAmount ->
                      if (verticalCrop && state.aspectRatio in setOf(AspectRatioOption.PORTRAIT_9_16, AspectRatioOption.SQUARE_1_1) && size.width > 0) {
                        change.consume()
                        onCropOffsetChange((state.cropOffsetX + dragAmount / size.width * 2f).coerceIn(-1f, 1f), state.cropOffsetY)
                      }
                    }
                  }
                  .testTag("editor_video_preview"),
            ) {
              AndroidView(
                factory = { ctx ->
                  TextureView(ctx).also { textureView ->
                    attachedTextureView[0] = textureView
                    textureView.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                      val videoSize = exoPlayer.videoSize
                      applyCenterCrop(view as TextureView, videoSize.width, videoSize.height, verticalCrop, state.cropOffsetX)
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
                  applyCenterCrop(textureView, videoSize.width, videoSize.height, verticalCrop, state.cropOffsetX)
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
              shape = CircleShape,
              color = Color(0xD9141A20),
              border = BorderStroke(1.dp, Color.White.copy(alpha = .08f)),
              modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp).height(44.dp),
            ) {
              Row(Modifier.fillMaxSize().padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${SampleKlyroCatalog.formatSeconds(state.playheadSeconds.toInt())} / ${SampleKlyroCatalog.formatSeconds(state.totalDurationSeconds)}", fontFamily = KlyroMonoFontFamily, fontSize = 12.sp, color = Color(0xFFF2F5F8), maxLines = 1)
                Surface(onClick = onTogglePlayback, shape = CircleShape, color = LocalKlyroThemeSpec.current.accent, modifier = Modifier.size(32.dp)) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (state.isPlaying) "Pause preview" else "Play preview", tint = LocalKlyroThemeSpec.current.onAccentInk, modifier = Modifier.size(19.dp))
                  }
                }
                Slider(value = state.playheadSeconds.coerceIn(0f, state.totalDurationSeconds.coerceAtLeast(1).toFloat()),
                  onValueChange = { value -> exoPlayer.seekTo((value * 1000f).toLong()); onPlaybackPositionChange((value * 1000f).toLong()) },
                  valueRange = 0f..state.totalDurationSeconds.coerceAtLeast(1).toFloat(), modifier = Modifier.weight(1f).height(24.dp))
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimeReadout("IN", SampleKlyroCatalog.formatSeconds(state.trimStartSeconds.toInt()))
            TimeReadout("OUT", SampleKlyroCatalog.formatSeconds(state.trimEndSeconds.toInt()))
          }
          RangeSlider(
            value = state.trimStartSeconds..state.trimEndSeconds,
            onValueChange = { onTrimChange(it.start, it.endInclusive) },
            valueRange = 0f..state.totalDurationSeconds.coerceAtLeast(2).toFloat(),
            colors = SliderDefaults.colors(
              thumbColor = LocalKlyroThemeSpec.current.accent,
              activeTrackColor = LocalKlyroThemeSpec.current.accent,
              inactiveTrackColor = Color(0xFF26313E),
            ),
            modifier = Modifier.fillMaxWidth().testTag("editor_trim_slider"),
          )
          Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            EditorOptionPill("-0.1s", false) {
              onTrimChange((state.trimStartSeconds - .1f).coerceAtLeast(0f), state.trimEndSeconds)
            }
            Surface(shape = CircleShape, color = Color(0xFF141A20), border = BorderStroke(1.dp, LocalKlyroThemeSpec.current.accent)) {
              Text("%.1fs".format(state.trimEndSeconds - state.trimStartSeconds), color = LocalKlyroThemeSpec.current.accent,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
            }
            EditorOptionPill("+0.1s", false) {
              onTrimChange(state.trimStartSeconds, (state.trimEndSeconds + .1f).coerceAtMost(state.totalDurationSeconds.toFloat()))
            }
          }
        }
        Surface(
          onClick = { showMoreTools = true },
          shape = CircleShape, color = Color(0xFF141A20),
          border = BorderStroke(1.dp, Color(0xFF26313E)),
          modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text("▲ More Tools & Options", color = Color(0xFFF2F5F8), fontWeight = FontWeight.SemiBold)
          }
        }
        if (showMoreTools) {
          ModalBottomSheet(
            onDismissRequest = { showMoreTools = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF11161C),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
              Text("More Tools & Options", color = Color(0xFFF2F5F8), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text("Aspect Ratio", color = Color(0xFF9AA8B5), style = MaterialTheme.typography.labelMedium)
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                AspectRatioOption.entries.forEach { option ->
                  EditorOptionPill(option.label, state.aspectRatio == option, Modifier.weight(1f)) { onAspectRatioChange(option) }
                }
              }
              Text("Framing Mode", color = Color(0xFF9AA8B5), style = MaterialTheme.typography.labelMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorOptionPill("Crop (Fill)", verticalCrop) { verticalCrop = true }
                EditorOptionPill("Fit", !verticalCrop) { verticalCrop = false }
              }
              Text("Audio & Grid", color = Color(0xFF9AA8B5), style = MaterialTheme.typography.labelMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorOptionPill("Mute Audio", muteAudio) { muteAudio = !muteAudio }
                EditorOptionPill("3×3 Grid", state.showRuleOfThirds) { onToggleRuleOfThirds() }
              }
              Text("Playback & Export Speed", color = Color(0xFF9AA8B5), style = MaterialTheme.typography.labelMedium)
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(.5f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                  EditorOptionPill("\${speed}x", playbackSpeed == speed, Modifier.weight(1f)) { playbackSpeed = speed }
                }
              }
              Text("Quick Clip Length", color = Color(0xFF9AA8B5), style = MaterialTheme.typography.labelMedium)
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(3, 5, 8, 10).forEach { seconds ->
                  EditorOptionPill("\${seconds}s", false, Modifier.weight(1f)) {
                    onTrimChange(state.trimStartSeconds, (state.trimStartSeconds + seconds).coerceAtMost(state.totalDurationSeconds.toFloat()))
                  }
                }
              }
            }
          }
        }

      }
    }
  }
}


@Composable
private fun EditorOptionPill(
  label: String,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val spec = LocalKlyroThemeSpec.current
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (selected) spec.accent else Color(0xFF141A20),
    border = BorderStroke(1.dp, if (selected) spec.accent else Color(0xFF26313E)),
    modifier = modifier.height(38.dp),
  ) {
    Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
      Text(label, color = if (selected) spec.onAccentInk else Color(0xFFE5EBF0), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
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

private fun applyCenterCrop(
  textureView: TextureView,
  videoWidth: Int,
  videoHeight: Int,
  isCropFillMode: Boolean = true,
  panOffsetX: Float = 0f,
) {
  val viewWidth = textureView.width
  val viewHeight = textureView.height
  if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
  val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
  val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
  val scaleX: Float
  val scaleY: Float
  if (isCropFillMode) {
    if (videoRatio > viewRatio) { scaleX = videoRatio / viewRatio; scaleY = 1f }
    else { scaleX = 1f; scaleY = viewRatio / videoRatio }
  } else {
    if (videoRatio > viewRatio) { scaleX = 1f; scaleY = viewRatio / videoRatio }
    else { scaleX = videoRatio / viewRatio; scaleY = 1f }
  }
  val maxPanPx = viewWidth * (scaleX - 1f).coerceAtLeast(0f) / 2f
  val transform = Matrix().apply {
    setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    postTranslate(panOffsetX.coerceIn(-1f, 1f) * maxPanPx, 0f)
  }
  textureView.setTransform(transform)
  textureView.invalidate()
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
