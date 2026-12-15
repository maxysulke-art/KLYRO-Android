package com.example.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bulk.BulkClipBatchProcessor
import com.example.bulk.BulkClipBatchState
import com.example.bulk.BulkClipItem
import com.example.ui.components.KlyroTab
import com.example.ui.components.NavDock
import com.example.ui.screens.DownloaderTabScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TranscriptScreen
import com.example.viewmodel.KlyroViewModel

@Composable
fun KlyroNavGraph(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val klyroViewModel: KlyroViewModel = viewModel()
  val maglevState by klyroViewModel.maglevState.collectAsState()
  var selectedTab by rememberSaveable { mutableStateOf(KlyroTab.HOME) }
  var sourceUrl by rememberSaveable { mutableStateOf("") }
  val clips = remember { mutableStateListOf<BulkClipItem>() }
  val batch by BulkClipBatchState.state.collectAsState()

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = androidx.compose.ui.graphics.Color(0xFFECEFF7),
    bottomBar = { NavDock(selectedTab) { selectedTab = it } },
  ) { insets ->
    Box(Modifier.fillMaxSize().padding(insets)) {
      when (selectedTab) {
        KlyroTab.HOME -> HomeScreen(
          onOpenTranscript = { selectedTab = KlyroTab.TRANSCRIPT },
          onOpenEditor = { selectedTab = KlyroTab.EDITOR },
        )
        KlyroTab.DOWNLOADER -> DownloaderTabScreen(
          state = maglevState,
          onBack = {},
          onUrlChange = klyroViewModel::updateMaglevUrl,
          onSelectQuality = klyroViewModel::selectMaglevQuality,
          onStartDownload = klyroViewModel::startMaglevDownload,
          onCancelDownload = klyroViewModel::cancelMaglevDownload,
          onOpenInEditor = {
            klyroViewModel.loadMaglevResultIntoEditor()
            selectedTab = KlyroTab.EDITOR
          },
        )
        KlyroTab.TRANSCRIPT -> TranscriptScreen(
          onClipsParsed = { url, parsed ->
            sourceUrl = url
            clips.clear()
            clips.addAll(parsed)
            selectedTab = KlyroTab.EDITOR
          },
        )
        KlyroTab.EDITOR -> EditorScreen(
          clips = clips,
          sourceUrl = sourceUrl,
          batch = batch,
          onClipToggle = { index, checked ->
            if (index in clips.indices) clips[index] = clips[index].copy(selected = checked)
          },
          onStartBatch = {
            BulkClipBatchProcessor.enqueue(context, sourceUrl, clips.filter { it.selected })
          },
        )
        KlyroTab.SETTINGS -> SettingsScreen()
      }
    }
  }
}
