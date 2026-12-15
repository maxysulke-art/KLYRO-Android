package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ExportResult
import com.example.data.SavedTranscript
import com.example.data.TranscriptFileExporter
import com.example.data.YoutubeDlEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun DownloaderFeasibilityScreen() {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var url by remember { mutableStateOf("") }
  var startTime by remember { mutableStateOf("00:00:00") }
  var endTime by remember { mutableStateOf("00:00:30") }
  var transcriptLanguage by remember { mutableStateOf("auto") }
  var busy by remember { mutableStateOf(false) }
  var engineReady by remember { mutableStateOf(false) }
  var status by remember { mutableStateOf("Initializing downloader engine…") }
  var transcript by remember { mutableStateOf("") }
  var transcriptStatus by remember { mutableStateOf("") }
  var savedTranscript by remember { mutableStateOf<SavedTranscript?>(null) }
  var lastExport by remember { mutableStateOf<ExportResult?>(null) }
  var engineVersions by remember { mutableStateOf<Pair<String, String>?>(null) }
  val logs = remember { mutableStateListOf<String>() }

  fun log(line: String) {
    logs.add(0, line)
    if (logs.size > 120) logs.removeAt(logs.lastIndex)
  }

  LaunchedEffect(Unit) {
    try {
      withContext(Dispatchers.IO) { YoutubeDlEngine.initialize(context.applicationContext) }
      engineReady = true
      status = "Engine ready · arm64 build · 4 concurrent fragments"
      log("Engine initialized. FFmpeg support loaded. Fragment concurrency: ${YoutubeDlEngine.CONCURRENT_FRAGMENTS}.")
    } catch (error: Exception) {
      status = "Engine initialization failed: ${error.message ?: "Unknown error"}"
      log(status)
    }
  }

  fun launchTask(label: String, task: suspend () -> Unit) {
    if (busy || !engineReady) return
    scope.launch {
      busy = true
      status = label
      log(label)
      try {
        task()
      } catch (error: Exception) {
        status = "Failed: ${error.message ?: error.javaClass.simpleName}"
        log(status)
      } finally {
        busy = false
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text("KLYRO · Downloader feasibility", style = MaterialTheme.typography.headlineSmall)
    Text("Single-screen engine test · arm64-v8a · GPL-3.0 engine (test branch only)", style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(
      value = url,
      onValueChange = { url = it },
      modifier = Modifier.fillMaxWidth(),
      label = { Text("YouTube video URL") },
      placeholder = { Text("https://www.youtube.com/watch?v=…") },
      singleLine = true
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(value = startTime, onValueChange = { startTime = it }, modifier = Modifier.weight(1f), label = { Text("Clip start") }, singleLine = true)
      OutlinedTextField(value = endTime, onValueChange = { endTime = it }, modifier = Modifier.weight(1f), label = { Text("Clip end") }, singleLine = true)
    }

    Button(
      onClick = {
        launchTask("Downloading full video (up to 720p)…") {
          val result = withContext(Dispatchers.IO) {
            YoutubeDlEngine.download720p(context.applicationContext, url.trim()) { line ->
              withContextMainLog(scope) { log(line) }
            }
          }
          lastExport = result
          status = "Video download complete."
          log("Completed: ${result.displayName}")
        }
      },
      enabled = engineReady && !busy && url.isNotBlank(),
      modifier = Modifier.fillMaxWidth()
    ) { Text("Download video · 720p · 4 fragments") }

    Text("Transcript language", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      listOf("auto" to "Original", "en" to "English", "hi" to "Hindi").forEach { (code, label) ->
        if (transcriptLanguage == code) {
          Button(onClick = { transcriptLanguage = code }, enabled = !busy) { Text(label) }
        } else {
          OutlinedButton(onClick = { transcriptLanguage = code }, enabled = !busy) { Text(label) }
        }
      }
    }
    Button(
      onClick = {
        launchTask("Fetching selected-language captions…") {
          val result = withContext(Dispatchers.IO) {
            YoutubeDlEngine.fetchTranscript(context.applicationContext, url.trim(), transcriptLanguage) { line ->
              withContextMainLog(scope) { log(line) }
            }
          }
          transcript = result
          savedTranscript = null
          transcriptStatus = "Transcript ready · timestamped plain text."
          status = "Transcript ready."
          log("Transcript loaded and formatted as plain text.")
        }
      },
      enabled = engineReady && !busy && url.isNotBlank(),
      modifier = Modifier.fillMaxWidth()
    ) { Text("Get transcript") }

    Button(
      onClick = {
        launchTask("Downloading selected clip range…") {
          val start = parseTime(startTime)
          val end = parseTime(endTime)
          require(start != null && end != null && end > start) {
            "Use HH:MM:SS (or MM:SS) and make sure end is after start."
          }
          val result = withContext(Dispatchers.IO) {
            YoutubeDlEngine.downloadClip(context.applicationContext, url.trim(), start, end) { line ->
              withContextMainLog(scope) { log(line) }
            }
          }
          lastExport = result
          status = "Clip download complete."
          log("Completed clip: ${result.displayName}")
        }
      },
      enabled = engineReady && !busy && url.isNotBlank(),
      modifier = Modifier.fillMaxWidth()
    ) { Text("Download clip · start to end") }

    Button(
      onClick = {
        launchTask("Updating yt-dlp engine…") {
          val versions = withContext(Dispatchers.IO) { YoutubeDlEngine.updateEngine(context.applicationContext) }
          engineVersions = versions
          status = "Engine update finished."
          log("Engine version: ${versions.first} → ${versions.second}")
        }
      },
      enabled = engineReady && !busy,
      modifier = Modifier.fillMaxWidth()
    ) { Text("Update engine") }

    if (busy) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircularProgressIndicator()
        Text("Working in background…")
      }
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    lastExport?.let { result ->
      Divider()
      Text("Last export", style = MaterialTheme.typography.titleMedium)
      Text("File: ${result.displayName}")
      Text("Size: ${formatBytes(result.sizeBytes)}")
      Text("Time: ${"%.2f".format(Locale.US, result.elapsedMillis / 1000.0)} s")
      Text("Average speed: ${"%.2f".format(Locale.US, result.averageSpeedMbPerSecond)} MB/s")
      Text("Location: Movies/KLYRO_Exports/")
      Button(onClick = { openExport(context, result.uri) }) { Text("Open exported file") }
    }

    engineVersions?.let { versions ->
      Divider()
      Text("Engine version before: ${versions.first}")
      Text("Engine version after: ${versions.second}")
    }

    if (transcript.isNotBlank()) {
      Divider()
      Text("Transcript · plain text", style = MaterialTheme.typography.titleMedium)
      Text(transcriptStatus, style = MaterialTheme.typography.bodySmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = {
          clipboard.setText(AnnotatedString(transcript))
          transcriptStatus = "Copied full transcript to clipboard."
          status = transcriptStatus
        }) { Text("Copy") }
        OutlinedButton(onClick = {
          launchTask("Saving transcript .txt…") {
            val id = Regex("(?:v=|youtu\\.be/|/shorts/)([A-Za-z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1) ?: "video"
            val saved = withContext(Dispatchers.IO) {
              TranscriptFileExporter.save(context.applicationContext, transcript, id)
            }
            savedTranscript = saved
            transcriptStatus = "Saved: ${saved.savedPath}"
            status = "Transcript saved successfully."
          }
        }, enabled = !busy) { Text("Save .txt") }
        OutlinedButton(onClick = {
          launchTask("Preparing transcript share…") {
            val saved = savedTranscript ?: withContext(Dispatchers.IO) {
              val id = Regex("(?:v=|youtu\\.be/|/shorts/)([A-Za-z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1) ?: "video"
              TranscriptFileExporter.save(context.applicationContext, transcript, id)
            }
            savedTranscript = saved
            val intent = Intent.createChooser(TranscriptFileExporter.createShareIntent(context, saved), "Share transcript")
            ContextCompat.startActivity(context, intent, null)
            transcriptStatus = "Opening share sheet for ${saved.displayName}."
            status = transcriptStatus
          }
        }, enabled = !busy) { Text("Share .txt") }
      }
      Surface(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp), tonalElevation = 1.dp) {
        Text(transcript, modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
      }
    }

    Divider()
    Text("Live log", style = MaterialTheme.typography.titleMedium)
    Surface(modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 240.dp), tonalElevation = 1.dp) {
      Column(Modifier.padding(10.dp).verticalScroll(rememberScrollState())) {
        logs.forEach { line ->
          Text(line, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
          Spacer(Modifier.height(4.dp))
        }
      }
    }
    Text("Only save videos and captions you own or have permission to download. Exports require Android 10 or newer for shared Downloads storage.", style = MaterialTheme.typography.bodySmall)
  }
}

private fun parseTime(value: String): Long? = com.example.model.DownloadMetrics.parseTimeSeconds(value)
private fun formatBytes(bytes: Long): String = String.format(Locale.US, "%.2f MB", bytes.toDouble() / (1024.0 * 1024.0))

private fun openExport(context: Context, uri: Uri) {
  try {
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "video/*")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(intent)
  } catch (_: Exception) { }
}

private fun withContextMainLog(scope: kotlinx.coroutines.CoroutineScope, action: () -> Unit) {
  scope.launch(Dispatchers.Main) { action() }
}
