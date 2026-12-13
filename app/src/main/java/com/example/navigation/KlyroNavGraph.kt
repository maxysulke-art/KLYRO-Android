package com.example.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppearanceDataStore
import com.example.ui.components.KlyroFloatingNavBar
import com.example.ui.components.KlyroPrimaryTab
import com.example.ui.components.KlyroQuickAction
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LocalVideoEditorScreen
import com.example.ui.screens.DownloaderScreen
import com.example.ui.screens.Mp4ImporterScreen
import com.example.ui.screens.YouTubePlannerScreen
import com.example.ui.settings.SettingsHubScreen
import com.example.ui.settings.SettingsDetailScreen
import com.example.ui.settings.SettingsPage
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroVisualStyle
import com.example.viewmodel.KlyroViewModel
import kotlinx.coroutines.launch

object KlyroRoutes {
  const val HOME = "home"
  const val LIBRARY = "library"
  const val YOUTUBE_PLANNER = "youtube_planner"
  const val DOWNLOADER = "youtube_downloader"
  const val MP4_IMPORTER = "mp4_importer"
  const val LOCAL_EDITOR = "local_editor"
  const val EXPORT = "export"
  const val APPEARANCE = "appearance"
  const val SETTINGS = "settings"
  const val ACCOUNT_SETTINGS = "settings/account"
  const val DOWNLOAD_SETTINGS = "settings/download"
  const val PLAYER_SETTINGS = "settings/player"
  const val EDITOR_SETTINGS = "settings/editor"
  const val GENERAL_SETTINGS = "settings/general"
  const val STORAGE_SETTINGS = "settings/storage"
  const val ABOUT_SETTINGS = "settings/about"
}

private data class PrimaryDestination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun KlyroNavGraph(
  modifier: Modifier = Modifier,
  navController: NavHostController = rememberNavController(),
  viewModel: KlyroViewModel = viewModel(),
  appearanceStyle: KlyroVisualStyle = KlyroVisualStyle.MINIMALISM,
  appearanceMode: KlyroColorMode = KlyroColorMode.DARK,
  onAppearanceStyleChange: (KlyroVisualStyle) -> Unit = {},
  onAppearanceModeChange: (KlyroColorMode) -> Unit = {},
) {
  val context = LocalContext.current
  val store = androidx.compose.runtime.remember(context) { AppearanceDataStore(context) }
  val settings by store.settings.collectAsStateWithLifecycle(initialValue = com.example.data.SettingsPreferences())
  val scope = rememberCoroutineScope()
  val recentProjects by viewModel.recentProjects.collectAsStateWithLifecycle()
  val plannerState by viewModel.plannerState.collectAsStateWithLifecycle()
  val downloaderState by viewModel.downloaderState.collectAsStateWithLifecycle()
  val mp4State by viewModel.mp4State.collectAsStateWithLifecycle()
  val editorState by viewModel.editorState.collectAsStateWithLifecycle()
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()
  val backStack by navController.currentBackStackEntryAsState()
  val currentRoute = backStack?.destination?.route
  val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
  val selectedTab = when (currentRoute) {
    KlyroRoutes.HOME, KlyroRoutes.LIBRARY -> KlyroPrimaryTab.HOME
    KlyroRoutes.DOWNLOADER, KlyroRoutes.MP4_IMPORTER, KlyroRoutes.YOUTUBE_PLANNER -> KlyroPrimaryTab.DOWNLOADER
    KlyroRoutes.LOCAL_EDITOR, KlyroRoutes.EXPORT -> KlyroPrimaryTab.EDITOR
    else -> KlyroPrimaryTab.SETTINGS
  }
  Scaffold(
    modifier = modifier,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      KlyroFloatingNavBar(
        selectedTab = selectedTab,
        onTabSelected = { tab ->
          val route = when (tab) {
            KlyroPrimaryTab.HOME -> KlyroRoutes.HOME
            KlyroPrimaryTab.DOWNLOADER -> KlyroRoutes.DOWNLOADER
            KlyroPrimaryTab.EDITOR -> KlyroRoutes.LOCAL_EDITOR
            KlyroPrimaryTab.SETTINGS -> KlyroRoutes.SETTINGS
          }
          navController.navigate(route) {
            popUpTo(KlyroRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
          }
        },
        onQuickAction = { action ->
          when (action) {
            KlyroQuickAction.PASTE_YOUTUBE_URL -> {
              clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(viewModel::updateDownloaderUrl)
              navController.navigate(KlyroRoutes.DOWNLOADER)
            }
            KlyroQuickAction.IMPORT_LOCAL_MP4 -> navController.navigate(KlyroRoutes.MP4_IMPORTER)
          }
        },
      )
    },
  ) { contentPadding ->
    NavHost(
      navController = navController,
      startDestination = KlyroRoutes.HOME,
      modifier = Modifier.padding(contentPadding),
      enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeIn(tween(220)) },
      exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeOut(tween(180)) },
      popEnterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(260)) + fadeIn(tween(220)) },
      popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(260)) + fadeOut(tween(180)) },
    ) {
      composable(KlyroRoutes.HOME) {
        HomeScreen(recentProjects, { navController.navigate(KlyroRoutes.YOUTUBE_PLANNER) },
          { navController.navigate(KlyroRoutes.DOWNLOADER) }, { navController.navigate(KlyroRoutes.MP4_IMPORTER) },
          { navController.navigate(KlyroRoutes.LOCAL_EDITOR) }, { navController.navigate(KlyroRoutes.LIBRARY) },
          { navController.navigate(KlyroRoutes.APPEARANCE) }, viewModel::updateDownloaderUrl)
      }
      composable(KlyroRoutes.LIBRARY) { LibraryScreen(recentProjects, { project -> viewModel.openProjectInEditor(project); navController.navigate(KlyroRoutes.LOCAL_EDITOR) }, onImport = { navController.navigate(KlyroRoutes.MP4_IMPORTER) }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.SETTINGS) {
        SettingsHubScreen(settings, { key, value -> scope.launch { store.setBooleanSetting(key, value) } }, { key, value -> scope.launch { store.setStringSetting(key, value) } }, appearanceMode == KlyroColorMode.AMOLED, { enabled -> onAppearanceModeChange(if (enabled) KlyroColorMode.AMOLED else KlyroColorMode.DARK) }, onOpen = { page -> navController.navigate(page.route) })
      }
      composable(KlyroRoutes.APPEARANCE) {
        AppearanceScreen(appearanceStyle, appearanceMode, onAppearanceStyleChange, onAppearanceModeChange,
          onBack = { navController.popBackStack() })
      }
      composable(KlyroRoutes.ACCOUNT_SETTINGS) { SettingsDetailScreen(SettingsPage.ACCOUNT, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.DOWNLOAD_SETTINGS) { SettingsDetailScreen(SettingsPage.DOWNLOAD, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.PLAYER_SETTINGS) { SettingsDetailScreen(SettingsPage.PLAYER, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.EDITOR_SETTINGS) { SettingsDetailScreen(SettingsPage.EDITOR, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.GENERAL_SETTINGS) { SettingsDetailScreen(SettingsPage.GENERAL, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.STORAGE_SETTINGS) { SettingsDetailScreen(SettingsPage.STORAGE, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.ABOUT_SETTINGS) { SettingsDetailScreen(SettingsPage.ABOUT, settings, { k, v -> scope.launch { store.setStringSetting(k, v) } }, { k, v -> scope.launch { store.setBooleanSetting(k, v) } }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.YOUTUBE_PLANNER) {
        YouTubePlannerScreen(plannerState, { navController.popBackStack() }, viewModel::updatePlannerUrl, viewModel::updatePlannerStart,
          viewModel::updatePlannerEnd, viewModel::applyPlannerSamplePreset, viewModel::generateClipLink, viewModel::togglePlannerPreviewPlayback,
          { viewModel.sendClipToDownloader(); navController.navigate(KlyroRoutes.DOWNLOADER) })
      }
      composable(KlyroRoutes.DOWNLOADER) {
        DownloaderScreen(downloaderState, { navController.popBackStack() }, viewModel::updateDownloaderUrl, viewModel::selectDownloaderFormat,
          viewModel::fetchDownloaderInfo, viewModel::updateDownloaderStart, viewModel::updateDownloaderEnd, viewModel::startDownloaderDownload,
          viewModel::cancelDownloaderDownload, { viewModel.loadDownloaderResultIntoEditor(); navController.navigate(KlyroRoutes.LOCAL_EDITOR) })
      }
      composable(KlyroRoutes.MP4_IMPORTER) {
        Mp4ImporterScreen(mp4State, { navController.popBackStack() }, viewModel::updateMp4Url, viewModel::startMp4Import,
          viewModel::cancelMp4Import, { viewModel.loadMp4ResultIntoEditor(); navController.navigate(KlyroRoutes.LOCAL_EDITOR) })
      }
      composable(KlyroRoutes.LOCAL_EDITOR) {
        LocalVideoEditorScreen(editorState, { navController.popBackStack() }, viewModel::onDeviceVideoPicked, viewModel::loadSampleClipInEditor,
          viewModel::toggleEditorPlayback, viewModel::updateTrimRange, viewModel::updateAspectRatio, viewModel::updateCropZoom,
          viewModel::updateCropOffset, viewModel::resetCrop, viewModel::toggleRuleOfThirds,
          { viewModel.prepareExportFromEditor(); navController.navigate(KlyroRoutes.EXPORT) })
      }
      composable(KlyroRoutes.EXPORT) {
        ExportScreen(exportState, { navController.popBackStack() }, { navController.popBackStack(KlyroRoutes.HOME, false) },
          viewModel::startSimulatedExport, viewModel::cancelExport, viewModel::markSavedToMoviesKlyro, viewModel::markShareTriggered)
      }
    }
  }
}
