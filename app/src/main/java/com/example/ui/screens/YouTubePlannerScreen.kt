package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.background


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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier



import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

import com.example.model.SampleKlyroCatalog
import com.example.model.YouTubePlannerState
import com.example.domain.YouTubeParser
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
        // Official YouTube embedded player. Playback errors switch to the real thumbnail.
        KlyroStudioCard(contentPadding = PaddingValues(12.dp)) {
          YouTubeEmbeddedPreview(
            videoId = YouTubeParser.extractYouTubeId(state.urlInput),
            startSeconds = parsedStart,
            endSeconds = parsedEnd,
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (YouTubeParser.extractYouTubeId(state.urlInput) != null) "YOUTUBE VIDEO PREVIEW" else "PASTE A YOUTUBE URL",
              style = MaterialTheme.typography.labelSmall,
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
                text = "To Maglev",
                icon = Icons.Rounded.Bolt,
                onClick = onSendToMaglev,
                modifier = Modifier.weight(1f).testTag("send_to_maglev_button"),
              )
            }
          }
        }

        PrototypeNoticeBanner(
          text = "The official YouTube player is used for preview. If embedding is blocked, KLYRO shows the video thumbnail; Maglev handles downloading separately.",
        )
      }
    }
  }
}




@Composable
private fun YouTubeEmbeddedPreview(
  videoId: String?,
  startSeconds: Int,
  endSeconds: Int,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val unavailable = remember(videoId) { mutableStateOf(false) }
  val start = startSeconds.coerceAtLeast(0)
  val end = endSeconds.takeIf { it > start } ?: (start + 1)
  val playerHtml = remember(videoId, start, end) {
    if (videoId == null) {
      """
        <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1"></head>
        <body style="margin:0;background:#101014;color:#a7a7b2;font:14px sans-serif;display:flex;align-items:center;justify-content:center;height:100vh">
        Paste a valid YouTube URL to load its preview.
        </body></html>
      """.trimIndent()
    } else {
      """
        <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
        <style>html,body,#player{margin:0;width:100%;height:100%;background:#000;overflow:hidden}</style></head>
        <body><div id="player"></div><script>
        var player;
        function onYouTubeIframeAPIReady(){
          player=new YT.Player('player',{width:'100%',height:'100%',videoId:'$videoId',
            playerVars:{playsinline:1,controls:1,rel:0,fs:1,start:$start,end:$end},
            events:{
              onReady:function(e){e.target.seekTo($start,true);},
              onError:function(e){try{KlyroBridge.onPlayerError(e.data);}catch(ignore){}}
            }});
        }
        var tag=document.createElement('script');tag.src='https://www.youtube.com/iframe_api';
        document.head.appendChild(tag);
        </script></body></html>
      """.trimIndent()
    }
  }
  val thumbnailHtml = remember(videoId) {
    if (videoId == null) playerHtml else """
      <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        html,body{margin:0;width:100%;height:100%;background:#101014;color:#fff;font-family:Arial,sans-serif}
        .frame{position:relative;width:100%;height:100%;display:flex;align-items:center;justify-content:center}
        img{width:100%;height:100%;object-fit:contain}
        .label{position:absolute;left:12px;bottom:12px;background:rgba(12,12,16,.88);padding:9px 12px;border-radius:7px;font-size:12px;font-weight:700;letter-spacing:.5px}
      </style></head><body><div class="frame">
      <img src="https://img.youtube.com/vi/$videoId/hqdefault.jpg" alt="YouTube thumbnail">
      <div class="label">PREVIEW ISN'T AVAILABLE</div></div></body></html>
    """.trimIndent()
  }
  val html = if (unavailable.value && videoId != null) thumbnailHtml else playerHtml

  AndroidView(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 200.dp)
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(14.dp))
      .testTag("planner_video_preview"),
    factory = { ctx ->
      WebView(ctx).apply {
        setBackgroundColor(android.graphics.Color.BLACK)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = true
        webChromeClient = WebChromeClient()
        addJavascriptInterface(object {
          @JavascriptInterface
          fun onPlayerError(errorCode: Int) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
              unavailable.value = true
            }
          }
        }, "KlyroBridge")
        tag = html
        loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
      }
    },
    update = { webView ->
      if (webView.tag != html) {
        webView.tag = html
        webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
      }
    },
  )
}
