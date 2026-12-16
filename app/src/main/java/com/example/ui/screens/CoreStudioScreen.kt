package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.ui.unit.dp
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.BulkDownloadWorker
import com.example.data.SmartBulkClipWorker
import com.example.model.ClipLineParser
import com.example.model.ClipSpec
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CoreStudioScreen() {
  var selectedTab by remember { mutableStateOf(0) }
  val tabs = listOf(
    Triple("Downloader", Icons.Outlined.Download, "Single Downloader"),
    Triple("Transcript", Icons.Outlined.Description, "Transcript"),
    Triple("Clipper", Icons.Outlined.ContentCut, "Smart Bulk Clipper")
  )
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      NavigationBar(modifier = Modifier.navigationBarsPadding()) {
        tabs.forEachIndexed { index, tab ->
          NavigationBarItem(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            icon = { Icon(tab.second, contentDescription = tab.first) },
            label = { Text(tab.first, maxLines = 1) },
            alwaysShowLabel = true
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
    ) {
      when (selectedTab) {
        0 -> BulkDownloaderCoreScreen()
        1 -> DownloaderFeasibilityScreen()
        else -> SmartBulkClipperCoreScreen()
      }
    }
  }
}

@Composable
private fun BulkDownloaderCoreScreen() {
  val context = LocalContext.current
  var url by remember { mutableStateOf("") }
  var quality by remember { mutableStateOf("1080p") }
  var status by remember { mutableStateOf("Paste one YouTube or Shorts URL.") }
  var progress by remember { mutableStateOf("") }
  var savedPath by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    val manager = WorkManager.getInstance(context)
    while (true) {
      val info = runCatching { withContext(Dispatchers.IO) { manager.getWorkInfosForUniqueWork("klyro-single-download").get().firstOrNull() } }.getOrNull()
      if (info != null) {
        busy = info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED
        val data = if (info.state.isFinished) info.outputData else info.progress
        if (info.state.isFinished) {
          status = when (info.state) {
            WorkInfo.State.SUCCEEDED -> data.getString("summary") ?: "Download complete."
            WorkInfo.State.FAILED -> "Download failed: ${data.getString("error") ?: "No error details were returned."}"
            WorkInfo.State.CANCELLED -> "Download cancelled."
            else -> info.state.name
          }
          savedPath = data.getString("savedPath").orEmpty()
          progress = ""
        } else {
          status = data.getString("stage") ?: "Queued"
          progress = buildString {
            append(data.getString("downloadLine").orEmpty())
            val percent = data.getInt("downloadProgress", -1)
            if (percent >= 0) append(if (isNotEmpty()) "\n" else "").append("Download: $percent%")
          }
        }
      }
      delay(800)
    }
  }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Text("Downloader", style = MaterialTheme.typography.headlineSmall)
    Text("Single video · 4K to 240p · closest available resolution fallback", style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(value = url, onValueChange = { url = it }, modifier = Modifier.fillMaxWidth(),
      label = { Text("YouTube / Shorts URL") }, placeholder = { Text("https://youtu.be/…") }, singleLine = true)
    Text("Video quality", style = MaterialTheme.typography.titleMedium)
    listOf(listOf("2160p", "1440p", "1080p", "720p"), listOf("480p", "360p", "240p")).forEach { rowOptions ->
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        rowOptions.forEach { option ->
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = quality == option,
              onClick = { quality = option },
              enabled = !busy,
              modifier = Modifier.size(32.dp),
            )
            Text(
              option,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(start = 2.dp),
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }
    }
    Button(enabled = !busy && url.isNotBlank(), onClick = {
      val cleanUrl = url.trim()
      if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
        status = "Enter a valid HTTP(S) URL."
        return@Button
      }
      val request = OneTimeWorkRequestBuilder<BulkDownloadWorker>()
        .setInputData(Data.Builder().putString("url", cleanUrl).putString("quality", quality).build()).build()
      WorkManager.getInstance(context).enqueueUniqueWork("klyro-single-download", ExistingWorkPolicy.REPLACE, request)
      status = "Download queued · $quality"
      progress = ""
      savedPath = ""
    }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Downloading…" else "Download video") }
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant) {
      Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(status, style = MaterialTheme.typography.bodyMedium)
        if (progress.isNotBlank()) Text(progress, style = MaterialTheme.typography.bodySmall)
        if (savedPath.isNotBlank()) Text("Saved path: $savedPath", style = MaterialTheme.typography.bodySmall)
      }
    }
    Text("Completed videos are verified and saved to Movies/KLYRO_Exports/. ZIP archives use Download/KLYRO_Exports/Smartly clipped/ because Android restricts non-media files in Movies.", style = MaterialTheme.typography.bodySmall)
  }
}

@Composable
private fun SmartBulkClipperCoreScreen() {
  val context = LocalContext.current
  var source by remember { mutableStateOf("") }
  var keepIndividual by remember { mutableStateOf(false) }
  var parseStatus by remember { mutableStateOf("Paste ranked clip lines to build your batch.") }
  var running by remember { mutableStateOf(false) }
  var workStatus by remember { mutableStateOf("") }
  var savedPath by remember { mutableStateOf("") }
  var liveErrors by remember { mutableStateOf("") }
  val clips = remember { mutableStateListOf<ClipSpec>() }

  LaunchedEffect(Unit) {
    val manager = WorkManager.getInstance(context)
    while (true) {
      val info = runCatching { withContext(Dispatchers.IO) { manager.getWorkInfosForUniqueWork("klyro-smart-clipper").get().firstOrNull() } }.getOrNull()
      if (info != null) {
        running = info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED
        val data = if (info.state.isFinished) info.outputData else info.progress
        if (info.state.isFinished) {
          workStatus = when (info.state) {
            WorkInfo.State.SUCCEEDED -> listOfNotNull(data.getString("summary"), data.getString("errors"))
              .filter(String::isNotBlank).joinToString("\n")
            WorkInfo.State.FAILED -> "FAILED: ${data.getString("error") ?: data.getString("errors") ?: "No error details were returned."}"
            WorkInfo.State.CANCELLED -> "Batch cancelled."
            else -> info.state.name
          }
          savedPath = data.getString("savedPath") ?: data.getString("archive").orEmpty()
        } else {
          data.getString("errors")?.takeIf(String::isNotBlank)?.let { liveErrors = it }
          data.getString("error")?.takeIf(String::isNotBlank)?.let { latest ->
            if (!liveErrors.contains(latest)) liveErrors = listOf(liveErrors, latest).filter(String::isNotBlank).joinToString("\n")
          }
          workStatus = buildString {
            append(data.getString("stage") ?: info.state.name)
            val done = data.getInt("done", 0)
            val total = data.getInt("total", 0)
            if (total > 0) append("\nRendered: $done / $total")
            val index = data.getInt("clipIndex", 0)
            val label = data.getString("clipLabel").orEmpty()
            if (index > 0) append("\nClip $index/$total · $label")
            val start = data.getString("clipStart")
            val end = data.getString("clipEnd")
            if (!start.isNullOrBlank() && !end.isNullOrBlank()) append("\nRange: $start–$end sec · ").append(data.getString("clipAudio").orEmpty())
            val download = data.getInt("downloadProgress", -1)
            if (download >= 0) append("\nDownload: $download%")
            val render = data.getInt("renderProgress", -1)
            if (render >= 0) append("\nRender: $render%")
            data.getString("downloadLine")?.takeIf(String::isNotBlank)?.let { append("\n").append(it) }
            data.getString("error")?.takeIf(String::isNotBlank)?.let { append("\nERROR: ").append(it) }
            liveErrors.takeIf(String::isNotBlank)?.let { append("\nClip errors:\n").append(it) }
          }
        }
      }
      delay(800)
    }
  }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Smart Bulk Clipper", style = MaterialTheme.typography.headlineSmall)
    Text("URL | start | end | MUTE or KEEP | label", style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(value = source, onValueChange = { source = it }, modifier = Modifier.fillMaxWidth(),
      label = { Text("Ranked clip lines") }, placeholder = { Text("https://youtu.be/… | 00:12 | 00:28 | KEEP | Best moment") }, minLines = 5)
    Button(onClick = {
      val result = ClipLineParser.parse(source)
      clips.clear()
      clips.addAll(result.clips)
      parseStatus = buildString {
        append("${result.clips.size} valid clips")
        if (result.errors.isNotEmpty()) append(" · ${result.errors.size} line errors:\n").append(result.errors.joinToString("\n"))
      }
    }, enabled = !running, modifier = Modifier.fillMaxWidth()) { Text("Parse clip list") }
    Text(parseStatus, style = MaterialTheme.typography.bodySmall)
    clips.forEachIndexed { index, clip ->
      Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Checkbox(checked = clip.selected, onCheckedChange = { clips[index] = clip.copy(selected = it) }, enabled = !running)
          Column(Modifier.weight(1f)) {
            Text(clip.label, style = MaterialTheme.typography.titleSmall)
            Text("${clip.startSeconds}s → ${clip.endSeconds}s · ${clip.audioMode}", style = MaterialTheme.typography.bodySmall)
            Text(clip.url, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
    Row {
      Switch(checked = keepIndividual, onCheckedChange = { keepIndividual = it }, enabled = !running)
      Text("Keep individual MP4s beside ZIP", modifier = Modifier.padding(start = 8.dp, top = 12.dp))
    }
    Button(enabled = !running && clips.any { it.selected }, onClick = {
      val selected = clips.filter { it.selected }
      val payload = JSONArray()
      selected.forEach { clip ->
        payload.put(JSONObject().put("url", clip.url).put("start", clip.startSeconds)
          .put("end", clip.endSeconds).put("mode", clip.audioMode).put("label", clip.label))
      }
      val request = OneTimeWorkRequestBuilder<SmartBulkClipWorker>()
        .setInputData(Data.Builder().putString("clips", payload.toString())
          .putBoolean("keep_individual", keepIndividual).build()).build()
      WorkManager.getInstance(context).enqueueUniqueWork("klyro-smart-clipper", ExistingWorkPolicy.REPLACE, request)
      workStatus = "Batch submitted · ${selected.size} clips."
      savedPath = ""
      liveErrors = ""
    }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Batch running…" else "Start smart clipping") }
    if (workStatus.isNotBlank()) {
      Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(workStatus, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
      }
    }
    if (savedPath.isNotBlank()) Text("Verified saved path: $savedPath", style = MaterialTheme.typography.bodySmall)
    Text("Source videos are downloaded once per URL. MP4 clips are saved in Movies; ZIP archives are verified in Download/KLYRO_Exports/Smartly clipped/.", style = MaterialTheme.typography.bodySmall)
  }
}
