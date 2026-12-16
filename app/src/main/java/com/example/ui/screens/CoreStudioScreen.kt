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

@Composable
fun CoreStudioScreen() {
  var selectedTab by remember { mutableStateOf(0) }
  val tabs = listOf(
    Triple("Downloader", Icons.Outlined.Download, "Bulk Downloader"),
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
  var links by remember { mutableStateOf("") }
  var quality by remember { mutableStateOf("720p") }
  var status by remember { mutableStateOf("Paste one YouTube or Shorts URL per line.") }
  var progress by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    val manager = WorkManager.getInstance(context)
    while (true) {
      val info = runCatching { manager.getWorkInfosForUniqueWork("klyro-bulk-download").get().firstOrNull() }.getOrNull()
      if (info != null) {
        busy = info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED
        val data = if (info.state == WorkInfo.State.SUCCEEDED || info.state == WorkInfo.State.FAILED) info.outputData else info.progress
        progress = if (info.state.isFinished) listOfNotNull(data.getString("summary"), data.getString("results"), data.getString("failures")).filter(String::isNotBlank).joinToString("\n") else if (info.state == WorkInfo.State.RUNNING) {
          "Processed ${data.getInt("done", 0)} / ${data.getInt("total", 0)} · ${data.getString("current").orEmpty()}"
        } else info.state.name
        if (info.state.isFinished) status = progress
      }
      delay(900)
    }
  }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Text("Bulk Downloader", style = MaterialTheme.typography.headlineSmall)
    Text("Sequential queue · background processing · per-link failure isolation", style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(value = links, onValueChange = { links = it }, modifier = Modifier.fillMaxWidth(),
      label = { Text("YouTube / Shorts links") }, placeholder = { Text("Paste multiple links, one per line") }, minLines = 5)
    Text("Quality", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      listOf("1080p", "720p", "Audio").forEach { option ->
        Row {
          RadioButton(selected = quality == option, onClick = { quality = option })
          Text(option, modifier = Modifier.padding(top = 12.dp))
        }
      }
    }
    Button(enabled = !busy && links.isNotBlank(), onClick = {
      val urls = links.lines().map(String::trim).filter(String::isNotBlank)
      if (urls.size > 50) { status = "Maximum queue size is 50 links."; return@Button }
      if (urls.any { !it.startsWith("https://") && !it.startsWith("http://") }) {
        status = "Every line must be an HTTP(S) URL."; return@Button
      }
      val request = OneTimeWorkRequestBuilder<BulkDownloadWorker>()
        .setInputData(Data.Builder().putString("urls", urls.joinToString("\n")).putString("quality", quality).build()).build()
      WorkManager.getInstance(context).enqueueUniqueWork("klyro-bulk-download", ExistingWorkPolicy.REPLACE, request)
      status = "Queue submitted · ${urls.size} items."
    }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Queue running…" else "Start queue") }
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant) {
      Column(Modifier.padding(14.dp)) {
        Text(status, style = MaterialTheme.typography.bodyMedium)
        if (progress.isNotBlank()) Text(progress, style = MaterialTheme.typography.bodySmall)
      }
    }
    Text("Downloads are saved to Movies/KLYRO_Exports. Failed links are reported without stopping later items.",
      style = MaterialTheme.typography.bodySmall)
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
  val clips = remember { mutableStateListOf<ClipSpec>() }

  LaunchedEffect(Unit) {
    val manager = WorkManager.getInstance(context)
    while (true) {
      val info = runCatching { manager.getWorkInfosForUniqueWork("klyro-smart-clipper").get().firstOrNull() }.getOrNull()
      if (info != null) {
        running = info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED
        val data = if (info.state.isFinished) info.outputData else info.progress
        workStatus = if (info.state.isFinished) listOfNotNull(data.getString("summary"), data.getString("errors"), data.getString("archive"), data.getString("error")).filter(String::isNotBlank).joinToString("\n") else if (info.state == WorkInfo.State.RUNNING) {
          "Rendered ${data.getInt("done", 0)} / ${data.getInt("total", 0)} · ${data.getString("current").orEmpty()}"
        } else info.state.name
      }
      delay(900)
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
    }, modifier = Modifier.fillMaxWidth()) { Text("Parse clip list") }
    Text(parseStatus, style = MaterialTheme.typography.bodySmall)
    clips.forEachIndexed { index, clip ->
      Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Checkbox(checked = clip.selected, onCheckedChange = { clips[index] = clip.copy(selected = it) })
          Column(Modifier.weight(1f)) {
            Text(clip.label, style = MaterialTheme.typography.titleSmall)
            Text("${clip.startSeconds}s → ${clip.endSeconds}s · ${clip.audioMode}", style = MaterialTheme.typography.bodySmall)
            Text(clip.url, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
    Row {
      Switch(checked = keepIndividual, onCheckedChange = { keepIndividual = it })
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
    }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Batch running…" else "Start smart clipping") }
    if (workStatus.isNotBlank()) Text(workStatus, style = MaterialTheme.typography.bodyMedium)
    Text("Sources are downloaded once per unique URL, processed sequentially, and removed from temporary storage after the batch. The ZIP is saved in Movies/KLYRO_Exports.",
      style = MaterialTheme.typography.bodySmall)
  }
}
