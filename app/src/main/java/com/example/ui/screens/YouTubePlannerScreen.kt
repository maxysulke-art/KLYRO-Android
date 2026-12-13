package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import androidx.compose.ui.viewinterop.AndroidView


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

        PrototypeNoticeBanner(
          text = "The official YouTube player is used for preview. If embedding is blocked, KLYRO shows the video thumbnail; Maglev handles downloading separately.",
        )
      }
    }
  }
}




private fun formatPlannerTime(totalSeconds: Int): String {
  val safeSeconds = totalSeconds.coerceAtLeast(0)
  return "%02d:%02d".format(safeSeconds / 60, safeSeconds % 60)
}

@Composable
private fun YouTubeEmbeddedPreview(
  videoId: String?,
  startSeconds: Int,
  endSeconds: Int,
  modifier: Modifier = Modifier,
) {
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
        <style>
          html,body,#player{margin:0;width:100%;height:100%;background:#101014;overflow:hidden}
          #poster{position:absolute;inset:0;z-index:5;display:flex;align-items:center;justify-content:center;background:#101014;cursor:pointer}
          #poster img{width:100%;height:100%;object-fit:cover}
          #play{position:absolute;width:64px;height:64px;border:0;border-radius:50%;background:rgba(124,92,255,.96);color:white;font-size:28px;box-shadow:0 8px 28px rgba(0,0,0,.45)}
          #posterText{position:absolute;left:12px;bottom:12px;padding:8px 11px;border-radius:8px;background:rgba(12,12,16,.88);color:#fff;font:700 11px Arial,sans-serif;letter-spacing:.6px}
        </style></head>
        <body><div id="player"></div>
        <div id="poster" onclick="startPreview()">
          <img src="https://i.ytimg.com/vi/$videoId/hqdefault.jpg" alt="Video thumbnail"
            onerror="this.onerror=null;this.src='https://img.youtube.com/vi/$videoId/mqdefault.jpg';">
          <button id="play" type="button" aria-label="Play preview">▶</button>
          <div id="posterText">TAP TO PREVIEW</div>
        </div>
        <script>
        var player; var playerReady=false; var fallbackSent=false; var pendingPlay=false;
        function startPreview(){
          pendingPlay=true;
          if(playerReady && player){try{player.playVideo();}catch(error){failPreview(-4);}}
        }
        function failPreview(code){
          if(fallbackSent)return; fallbackSent=true;
          try{KlyroBridge.onPlayerError(code);}catch(ignore){}
        }
        function onYouTubeIframeAPIReady(){
          try {
            player=new YT.Player('player',{width:'100%',height:'100%',videoId:'$videoId',
              playerVars:{playsinline:1,controls:1,rel:0,fs:1,start:$start,end:$end,enablejsapi:1,origin:'https://www.youtube.com'},
              events:{
                onReady:function(e){playerReady=true;if(pendingPlay){e.target.playVideo();}},
                onStateChange:function(e){
                  if(e.data===1){var poster=document.getElementById('poster');if(poster){poster.style.display='none';}}
                },
                onError:function(e){failPreview(e.data); }
              }});
          } catch(error) { failPreview(-2); }
        }
        var tag=document.createElement('script');
        tag.src='https://www.youtube.com/iframe_api';
        tag.onerror=function(){failPreview(-3);};
        document.head.appendChild(tag);
        setTimeout(function(){if(!playerReady){failPreview(-1);}},9000);
        </script></body></html>
      """.trimIndent()
    }
  }
  val thumbnailHtml = remember(videoId) {
    if (videoId == null) playerHtml else """
      <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        html,body{margin:0;width:100%;height:100%;background:#101014;color:#fff;font-family:Arial,sans-serif}
        .frame{position:relative;width:100%;height:100%;display:flex;align-items:center;justify-content:center;background:#101014}
        img{width:100%;height:100%;object-fit:contain}
        .label{position:absolute;left:12px;bottom:12px;background:rgba(12,12,16,.9);padding:9px 12px;border-radius:7px;font-size:12px;font-weight:700;letter-spacing:.5px}
        .missing{display:none;color:#a7a7b2;font-size:13px;font-weight:600}
      </style></head><body><div class="frame">
      <img id="thumb" src="https://i.ytimg.com/vi/$videoId/hqdefault.jpg" alt="YouTube thumbnail"
        onerror="if(this.dataset.retry!=='1'){this.dataset.retry='1';this.src='https://img.youtube.com/vi/$videoId/mqdefault.jpg';}else{this.style.display='none';document.getElementById('missing').style.display='block';}">
      <div id="missing" class="missing">THUMBNAIL UNAVAILABLE</div>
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
      val showFallback: () -> Unit = {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
          unavailable.value = true
        }
      }
      WebView(ctx).apply {
        setBackgroundColor(android.graphics.Color.rgb(16, 16, 20))
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = true
        settings.javaScriptCanOpenWindowsAutomatically = false
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
        webViewClient = object : WebViewClient() {
          override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?,
          ) {
            if (request?.isForMainFrame == true) showFallback()
          }

          override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: android.webkit.WebResourceResponse?,
          ) {
            if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 200) >= 400) {
              showFallback()
            }
          }
        }
        webChromeClient = WebChromeClient()
        addJavascriptInterface(object {
          @JavascriptInterface
          fun onPlayerError(errorCode: Int) {
            showFallback()
          }
        }, "KlyroBridge")
        tag = html
        loadDataWithBaseURL("https://www.youtube.com/", html, "text/html", "UTF-8", null)
      }
    },
    update = { webView ->
      if (webView.tag != html) {
        webView.tag = html
        webView.loadDataWithBaseURL("https://www.youtube.com/", html, "text/html", "UTF-8", null)
      }
    },
  )
}
