package com.example.ui.screens

import android.content.Intent
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.SavedTranscript
import com.example.data.TranscriptFileExporter
import com.example.data.YouTubeUrlNormalizer
import com.example.data.YoutubeDlEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DownloaderFeasibilityScreen() {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var url by remember { mutableStateOf("") }
  var engineReady by remember { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var extractionJob by remember { mutableStateOf<Job?>(null) }
  var status by remember { mutableStateOf("Preparing transcript extractor…") }
  var diagnostic by remember { mutableStateOf("") }
  var transcript by remember { mutableStateOf("") }
  var savedPath by remember { mutableStateOf("") }
  var savedTranscript by remember { mutableStateOf<SavedTranscript?>(null) }

  LaunchedEffect(savedTranscript?.uri) {
    if (savedTranscript != null) {
      delay(6_000)
      savedTranscript = null
    }
  }

  fun openInFiles(saved: SavedTranscript) {
    val fileIntent = Intent(Intent.ACTION_VIEW).setDataAndType(saved.uri, "text/plain")
      .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
      context.startActivity(fileIntent)
    } catch (_: android.content.ActivityNotFoundException) {
      try {
        val folderUri = DocumentsContract.buildDocumentUri(
          "com.android.externalstorage.documents", "primary:Download/KLYRO/Exports"
        )
        context.startActivity(
          Intent(Intent.ACTION_VIEW).setDataAndType(folderUri, "vnd.android.document/directory")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
      } catch (_: Exception) {
        Toast.makeText(context, "Saved in Downloads/KLYRO/Exports", Toast.LENGTH_LONG).show()
      }
    } catch (_: Exception) {
      Toast.makeText(context, "Saved in Downloads/KLYRO/Exports", Toast.LENGTH_LONG).show()
    }
  }

  LaunchedEffect(Unit) {
    status = try {
      withContext(Dispatchers.IO) { YoutubeDlEngine.initialize(context.applicationContext) }
      engineReady = true
      "Ready. Paste a YouTube URL."
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (error: Throwable) {
      diagnostic = error.message ?: error.javaClass.simpleName
      "Transcript extractor could not start."
    }
  }

  Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    savedTranscript?.let { saved ->
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            "Transcript exported",
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge
          )
          Text(
            "View in files",
            color = MaterialTheme.colorScheme.inversePrimary,
            modifier = Modifier.clickable { openInFiles(saved) }
          )
          Text(
            "×",
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.clickable { savedTranscript = null }
          )
        }
      }
    }

    Text("YouTube Transcript", style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
      value = url,
      onValueChange = { url = it },
      modifier = Modifier.fillMaxWidth(),
      label = { Text("YouTube video URL") },
      placeholder = { Text("https://youtu.be/...") },
      singleLine = true,
      enabled = !busy
    )

    Button(
      enabled = engineReady && !busy && url.isNotBlank(),
      modifier = Modifier.fillMaxWidth(),
      onClick = {
        busy = true
        transcript = ""
        diagnostic = ""
        savedPath = ""
        status = "Starting yt-dlp…"
        extractionJob = scope.launch {
          try {
            val normalizedUrl = YouTubeUrlNormalizer.normalize(url)
            status = "Extracting transcript…"
            transcript = withContext(Dispatchers.IO) {
              YoutubeDlEngine.fetchTranscript(context.applicationContext, normalizedUrl) { line ->
                scope.launch { status = line }
              }
            }
            status = "Transcript ready."
          } catch (cancelled: CancellationException) {
            status = "Extraction cancelled."
          } catch (error: Throwable) {
            diagnostic = generateSequence(error) { it.cause }
              .mapNotNull { it.message?.takeIf(String::isNotBlank) }
              .distinct()
              .joinToString("\n\n")
              .ifBlank { error.javaClass.simpleName }
            status = "Transcript extraction failed."
          } finally {
            busy = false
            extractionJob = null
          }
        }
      }
    ) { Text("Get transcript") }

    if (busy && extractionJob != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        CircularProgressIndicator()
        Text(status, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = {
          extractionJob?.cancel()
          status = "Cancelling…"
        }) { Text("Cancel") }
      }
    } else if (busy) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.bodyMedium)
      }
    } else {
      Text(status, style = MaterialTheme.typography.bodyMedium)
    }

    if (diagnostic.isNotBlank()) {
      Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
        Text(diagnostic, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
      }
    }

    if (transcript.isNotBlank()) {
      Text("Transcript preview", style = MaterialTheme.typography.titleMedium)
      Surface(
        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
      ) {
        Text(
          transcript,
          modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
          fontFamily = FontFamily.Monospace,
          style = MaterialTheme.typography.bodySmall
        )
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = {
            clipboard.setText(AnnotatedString(transcript))
            status = "Transcript copied."
          },
          modifier = Modifier.weight(1f)
        ) { Text("Copy") }
        Button(
          onClick = {
            busy = true
            scope.launch {
              try {
                val normalizedUrl = YouTubeUrlNormalizer.normalize(url)
                val id = Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{6,})")
                  .find(normalizedUrl)?.groupValues?.getOrNull(1) ?: "video"
                val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date())
                val header = buildString {
                  appendLine("KLYRO TRANSCRIPT EXPORT")
                  appendLine("Video ID: $id")
                  appendLine("Source URL: $normalizedUrl")
                  appendLine("Exported: $exportedAt")
                  appendLine()
                }
                val saved = withContext(Dispatchers.IO) {
                  TranscriptFileExporter.save(context.applicationContext, header + transcript, id)
                }
                savedTranscript = saved
                savedPath = saved.savedPath
                status = "Transcript exported."
              } catch (cancelled: CancellationException) {
                throw cancelled
              } catch (error: Throwable) {
                status = "Could not export transcript: ${error.message ?: "storage error"}"
              } finally {
                busy = false
              }
            }
          },
          enabled = !busy,
          modifier = Modifier.weight(1f)
        ) { Text("Export .txt") }
      }
      if (savedPath.isNotBlank()) {
        Text("Saved to $savedPath", style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}
