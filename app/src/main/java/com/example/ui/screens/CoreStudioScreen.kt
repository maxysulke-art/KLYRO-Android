package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.BulkDownloadWorker
import com.example.data.DownloadWorkerState
import com.example.data.YtDlpFormatSelector
import com.example.data.YouTubeUrlNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun CoreStudioScreen() {
  var selectedTab by remember { mutableStateOf(0) }
  val tabs = listOf("Downloader", "Transcript")
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      NavigationBar(modifier = Modifier.navigationBarsPadding()) {
        tabs.forEachIndexed { index, label ->
          NavigationBarItem(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            icon = { androidx.compose.material3.Icon(
              if (index == 0) Icons.Outlined.Download else Icons.Outlined.Description,
              contentDescription = label
            ) },
            label = { Text(label) },
            alwaysShowLabel = true
          )
        }
      }
    }
  ) { innerPadding ->
    androidx.compose.foundation.layout.Box(
      Modifier.fillMaxSize().padding(innerPadding)
    ) {
      if (selectedTab == 0) SingleVideoDownloaderScreen()
      else DownloaderFeasibilityScreen()
    }
  }
}

@Composable
private fun SingleVideoDownloaderScreen() {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var url by remember { mutableStateOf("") }
  var quality by remember { mutableStateOf("1080p") }
  var status by remember { mutableStateOf("Paste one YouTube video URL.") }
  var progress by remember { mutableStateOf(0) }
  var detail by remember { mutableStateOf("") }
  var savedPath by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    val manager = WorkManager.getInstance(context)
    while (true) {
      val info = runCatching {
        withContext(Dispatchers.IO) {
          manager.getWorkInfosForUniqueWork("klyro-single-download").get().firstOrNull()
        }
      }.getOrNull()
      if (info != null) {
        busy = info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED
        val data = if (info.state.isFinished) info.outputData else info.progress
        if (info.state.isFinished) {
          status = when (info.state) {
            WorkInfo.State.SUCCEEDED -> data.getString("summary") ?: "Download complete."
            WorkInfo.State.FAILED -> YtDlpFormatSelector.friendlyError(data.getString("error").orEmpty())
            WorkInfo.State.CANCELLED -> DownloadWorkerState.terminalMessage(info.state.name)
            else -> info.state.name
          }
          savedPath = data.getString("savedPath").orEmpty()
          detail = if (info.state == WorkInfo.State.FAILED) data.getString("error").orEmpty() else ""
          progress = if (info.state == WorkInfo.State.SUCCEEDED) 100 else 0
        } else {
          status = data.getString("stage") ?: "Download queued"
          progress = data.getInt("downloadProgress", 0).coerceIn(0, 100)
          detail = data.getString("downloadLine").orEmpty()
        }
      }
      delay(700)
    }
  }

  Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Text("Single-Video Downloader", style = MaterialTheme.typography.headlineSmall)
    Text("Download one video at a time. Finished videos are saved to Movies/KLYRO_Exports.", style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
      value = url, onValueChange = { url = it }, modifier = Modifier.fillMaxWidth(),
      label = { Text("YouTube video URL") }, placeholder = { Text("https://youtu.be/...") },
      singleLine = true, enabled = !busy
    )
    Text("Resolution", style = MaterialTheme.typography.titleMedium)
    YtDlpFormatSelector.supportedQualities.chunked(3).forEach { row ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        row.forEach { option ->
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(selected = quality == option, onClick = { quality = option }, enabled = !busy)
            Text(option, style = MaterialTheme.typography.bodyMedium)
          }
        }
        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
      }
    }
    Button(
      enabled = !busy && url.isNotBlank(),
      modifier = Modifier.fillMaxWidth(),
      onClick = {
        val clean = runCatching { YouTubeUrlNormalizer.normalize(url) }.getOrElse { error ->
          status = error.message ?: "Enter a valid YouTube video URL."
          return@Button
        }
        val request = OneTimeWorkRequestBuilder<BulkDownloadWorker>()
          .setInputData(Data.Builder().putString("url", clean).putString("quality", quality).build())
          .build()
        try {
          WorkManager.getInstance(context).enqueueUniqueWork(
            "klyro-single-download", ExistingWorkPolicy.REPLACE, request
          )
          status = "Download queued · $quality"
          savedPath = ""
          detail = ""
          progress = 0
        } catch (error: Throwable) {
          status = "Could not start download: " + (error.message ?: error.javaClass.simpleName)
          detail = error.stackTraceToString()
        }
      }
    ) { Text(if (busy) "Downloading…" else "Download video") }
    if (busy) {
      LinearProgressIndicator(
        progress = progress / 100f,
        modifier = Modifier.fillMaxWidth()
      )
      Button(
        onClick = {
          status = "Cancelling download…"
          runCatching {
            WorkManager.getInstance(context).cancelUniqueWork("klyro-single-download")
          }.onFailure { error ->
            status = "Could not cancel download: " + (error.message ?: error.javaClass.simpleName)
            detail = error.stackTraceToString()
          }
        },
        modifier = Modifier.fillMaxWidth()
      ) { Text("Cancel download") }
    }
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant) {
      Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(status, style = MaterialTheme.typography.bodyMedium)
        if (detail.isNotBlank()) {
          Text(detail, style = MaterialTheme.typography.bodySmall)
          OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(detail)) },
            modifier = Modifier.fillMaxWidth()
          ) { Text("Copy error details") }
        }
        if (savedPath.isNotBlank()) Text("Saved to: $savedPath", style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}