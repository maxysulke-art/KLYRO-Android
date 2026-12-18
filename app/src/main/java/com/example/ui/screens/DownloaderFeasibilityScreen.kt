package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import android.content.Intent
import android.provider.DocumentsContract
import android.widget.Toast
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.data.TranscriptFileExporter
import com.example.data.SavedTranscript
import com.example.data.TranscriptFormatOptions
import com.example.data.ErrorDetailsFormatter
import com.example.data.YoutubeDlEngine
import com.example.data.YouTubeUrlNormalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

@Composable
fun DownloaderFeasibilityScreen() {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var url by remember { mutableStateOf("") }
  var language by remember { mutableStateOf("en") }
  var engineReady by remember { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var extractionJob by remember { mutableStateOf<Job?>(null) }
  var status by remember { mutableStateOf("Preparing transcript extractor…") }
  var errorDetails by remember { mutableStateOf("") }
  var transcript by remember { mutableStateOf("") }
  var savedPath by remember { mutableStateOf("") }
  var savedTranscript by remember { mutableStateOf<SavedTranscript?>(null) }
  var includeTimestamps by remember { mutableStateOf(true) }
  var mergeParagraphs by remember { mutableStateOf(false) }
  var keepSoundTags by remember { mutableStateOf(true) }
  var keepCensoredPlaceholders by remember { mutableStateOf(true) }
  var captionSource by remember { mutableStateOf("YouTube captions") }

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
      "Ready. Paste a YouTube URL to extract its captions."
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (error: Throwable) {
      "Downloader engine could not start: ${error.message ?: "unknown error"}"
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
          Text("Transcript exported", color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
          Text("View in files", color = MaterialTheme.colorScheme.inversePrimary,
            modifier = Modifier.clickable { openInFiles(saved) })
          Text("×", color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.clickable { savedTranscript = null })
        }
      }
    }
    Text("YouTube Transcript", style = MaterialTheme.typography.headlineSmall)
    Text("Extract manual or auto-generated captions, preview them, and save a text file.", style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
      value = url, onValueChange = { url = it }, modifier = Modifier.fillMaxWidth(),
      label = { Text("YouTube video URL") }, placeholder = { Text("https://youtu.be/...") },
      singleLine = true, enabled = !busy
    )
    Text("Transcript cleanup & export", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
      Checkbox(checked = includeTimestamps, onCheckedChange = { includeTimestamps = it }, enabled = !busy)
      Text("Include timestamps")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Checkbox(checked = mergeParagraphs, onCheckedChange = { mergeParagraphs = it }, enabled = !busy)
      Text("Merge into clean paragraphs")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Checkbox(checked = keepSoundTags, onCheckedChange = { keepSoundTags = it }, enabled = !busy)
      Text("Keep [music] / [laughter] labels")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Checkbox(checked = keepCensoredPlaceholders, onCheckedChange = { keepCensoredPlaceholders = it }, enabled = !busy)
      Text("Keep [ __ ] censored placeholders")
    }
    Text("Caption language", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("en" to "English", "auto" to "Original / any").forEach { (code, label) ->
        if (language == code) Button(onClick = { language = code }, enabled = !busy) { Text(label) }
        else OutlinedButton(onClick = { language = code }, enabled = !busy) { Text(label) }
      }
    }
    Button(
      enabled = engineReady && !busy && url.isNotBlank(),
      modifier = Modifier.fillMaxWidth(),
      onClick = {
        busy = true
        transcript = ""
        errorDetails = ""
        savedPath = ""
        status = "Validating YouTube URL…"
        extractionJob = scope.launch {
          try {
            status = "Validating YouTube URL…"
            val normalizedUrl = YouTubeUrlNormalizer.normalize(url)
            status = "Checking manual and auto-generated captions…"
            var selectedSource = "YouTube captions"
            transcript = withContext(Dispatchers.IO) {
              YoutubeDlEngine.fetchTranscript(
                context.applicationContext,
                normalizedUrl,
                language,
                TranscriptFormatOptions(includeTimestamps, mergeParagraphs, keepSoundTags, keepCensoredPlaceholders)
              ) { line ->
                if (line.startsWith("Requesting one ")) selectedSource = line
                scope.launch {
                  when {
                    line.contains("Checking captions") -> status = "Checking captions…"
                    line.contains("Downloading") -> status = "Downloading captions…"
                    line.contains("Formatting") -> status = "Formatting transcript…"
                  }
                }
              }
            }
            captionSource = selectedSource
            status = "Transcript ready · " + selectedSource
          } catch (cancelled: CancellationException) {
            status = "Extraction cancelled."
          } catch (error: Throwable) {
            errorDetails = ErrorDetailsFormatter.format(error)
            val message = error.message.orEmpty()
            status = when {
              message.contains("no captions", true) -> "This video does not provide captions in the available languages."
              message.contains("timed out", true) -> "Caption extraction timed out. Check your connection and try again."
              message.contains("429") || message.contains("rate-limit", true) -> "YouTube is temporarily rate-limiting requests (HTTP 429). Wait and try again."
              message.contains("Only YouTube", true) || message.contains("valid YouTube", true) -> message
              message.contains("403") || message.contains("forbidden", true) -> "YouTube refused the caption request. Try again later."
              else -> "Could not extract captions: ${message.ifBlank { "please check the URL and try again." }}"
            }
          } finally {
            busy = false
            extractionJob = null
          }
        }
      }
    ) { Text(if (transcript.isNotBlank()) "Apply cleanup" else "Get transcript") }

    if (busy) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        CircularProgressIndicator()
        Text(status, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = {
          // Reset immediately; coroutine cancellation also destroys the active yt-dlp process.
          extractionJob?.cancel()
          extractionJob = null
          transcript = ""
          busy = false
          status = "Extraction cancelled."
        }) { Text("Cancel") }
      }
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    if (errorDetails.isNotBlank()) {
      Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(errorDetails, style = MaterialTheme.typography.bodySmall)
          OutlinedButton(onClick = {
            clipboard.setText(AnnotatedString(errorDetails))
            status = "Full error details copied."
          }) { Text("Copy full error details") }
        }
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
            status = "Transcript copied to clipboard."
          },
          modifier = Modifier.weight(1f)
        ) { Text("Copy") }
        Button(
          onClick = {
            busy = true
            scope.launch {
              try {
                val id = Regex("(?:v=|youtu\\.be/|/shorts/)([A-Za-z0-9_-]{6,})")
                  .find(url)?.groupValues?.getOrNull(1) ?: "video"
                val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date())
                val header = buildString {
                  appendLine("KLYRO TRANSCRIPT EXPORT")
                  appendLine("Video ID: " + id)
                  appendLine("Source URL: " + url.trim())
                  appendLine("Caption source/type: " + captionSource)
                  appendLine("Exported: " + exportedAt)
                  appendLine()
                }
                val saved = withContext(Dispatchers.IO) {
                  TranscriptFileExporter.save(context.applicationContext, header + transcript, id)
                }
                savedTranscript = saved
                savedPath = saved.savedPath
                status = "Transcript exported: " + saved.savedPath
              } catch (cancelled: CancellationException) {
                throw cancelled
              } catch (error: Throwable) {
                status = "Could not save transcript: ${error.message ?: "storage error"}"
              } finally {
                busy = false
              }
            }
          },
          enabled = !busy,
          modifier = Modifier.weight(1f)
        ) { Text("Export .txt") }
      }
      if (savedPath.isNotBlank()) Text("Saved to $savedPath", style = MaterialTheme.typography.bodySmall)
      Text(
        "Higher-quality audio transcription is not enabled in this build. YouTube captions remain the fast/free path; a Whisper or hosted transcription option would need a separate runtime or service.",
        style = MaterialTheme.typography.bodySmall
      )
    }
  }
}