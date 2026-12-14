package com.example.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LocalVideoEditorScreen
import com.example.ui.screens.DownloaderScreen
import com.example.ui.settings.SettingsHubScreen
import com.example.ui.settings.SettingsDetailScreen
import com.example.ui.settings.SettingsPage
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroAccentTheme
import com.example.viewmodel.KlyroViewModel
import kotlinx.coroutines.launch

object KlyroRoutes {
  const val HOME = "home"
  const val LIBRARY = "library"
  const val DOWNLOADER = "youtube_downloader"
  const val LOCAL_EDITOR = "local_editor"
  const val EXPORT = "export"
  const val SETTINGS = "settings"
  const val STORAGE_SETTINGS = "settings/storage"
  const val ABOUT_SETTINGS = "settings/about"
}

@Composable
fun KlyroNavGraph(
  modifier: Modifier = Modifier,
  navController: NavHostController = rememberNavController(),
  viewModel: KlyroViewModel = viewModel(),
  appearanceMode: KlyroColorMode = KlyroColorMode.DARK,
  onAppearanceModeChange: (KlyroColorMode) -> Unit = {},
  accentTheme: KlyroAccentTheme = KlyroAccentTheme.ELECTRIC_CYAN,
  onAccentThemeChange: (KlyroAccentTheme) -> Unit = {},
) {
  val context = LocalContext.current
  val store = androidx.compose.runtime.remember(context) { AppearanceDataStore(context) }
  val settings by store.settings.collectAsStateWithLifecycle(initialValue = com.example.data.SettingsPreferences())
  val scope = rememberCoroutineScope()
  val recentProjects by viewModel.recentProjects.collectAsStateWithLifecycle()
  val downloaderState by viewModel.downloaderState.collectAsStateWithLifecycle()
  val editorState by viewModel.editorState.collectAsStateWithLifecycle()
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()
  val backStack by navController.currentBackStackEntryAsState()
  val currentRoute = backStack?.destination?.route
  val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
  val selectedTab = when (currentRoute) {
    KlyroRoutes.HOME, KlyroRoutes.LIBRARY -> KlyroPrimaryTab.HOME
    KlyroRoutes.DOWNLOADER -> KlyroPrimaryTab.DOWNLOADER
    KlyroRoutes.LOCAL_EDITOR, KlyroRoutes.EXPORT -> KlyroPrimaryTab.EDITOR
    else -> KlyroPrimaryTab.SETTINGS
  }
  Box(modifier = modifier.fillMaxSize().background(Color(0xFF080B0E))) {
    NavHost(
      navController = navController,
      startDestination = KlyroRoutes.HOME,
      modifier = Modifier.fillMaxSize(),
      enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeIn(tween(220)) },
      exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeOut(tween(180)) },
      popEnterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(260)) + fadeIn(tween(220)) },
      popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(260)) + fadeOut(tween(180)) },
    ) {
      composable(KlyroRoutes.HOME) {
        HomeScreen(
          recentProjects = recentProjects,
          onNavigateToDownloader = { navController.navigate(KlyroRoutes.DOWNLOADER) },
          onNavigateToEditor = { navController.navigate(KlyroRoutes.LOCAL_EDITOR) },
          onOpenLibrary = { navController.navigate(KlyroRoutes.LIBRARY) },
          onOpenSettings = { navController.navigate(KlyroRoutes.SETTINGS) },
          onPasteUrl = viewModel::updateDownloaderUrl,
          autoClipboard = settings.clipboardAutoDetect,
        )
      }
      composable(KlyroRoutes.LIBRARY) { LibraryScreen(recentProjects, { project -> viewModel.openProjectInEditor(project); navController.navigate(KlyroRoutes.LOCAL_EDITOR) }, onImport = { navController.navigate(KlyroRoutes.LOCAL_EDITOR) }, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.SETTINGS) {
        SettingsHubScreen(settings, { key, value -> scope.launch { store.setBooleanSetting(key, value) } }, { key, value -> scope.launch { store.setStringSetting(key, value) } }, appearanceMode, onAppearanceModeChange, accentTheme, onAccentThemeChange, onOpen = { page -> navController.navigate(page.route) })
      }
      composable(KlyroRoutes.STORAGE_SETTINGS) { SettingsDetailScreen(SettingsPage.STORAGE, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.ABOUT_SETTINGS) { SettingsDetailScreen(SettingsPage.ABOUT, onBack = { navController.popBackStack() }) }
      composable(KlyroRoutes.DOWNLOADER) {
        DownloaderScreen(downloaderState, { navController.popBackStack() }, viewModel::updateDownloaderUrl, viewModel::selectDownloaderFormat,
          viewModel::fetchDownloaderInfo, viewModel::updateDownloaderStart, viewModel::updateDownloaderEnd, viewModel::startDownloaderDownload,
          viewModel::cancelDownloaderDownload, { viewModel.loadDownloaderResultIntoEditor(); navController.navigate(KlyroRoutes.LOCAL_EDITOR) })
      }
      composable(KlyroRoutes.LOCAL_EDITOR) {
        LocalVideoEditorScreen(editorState, { navController.popBackStack() }, viewModel::onDeviceVideoPicked,
          viewModel::toggleEditorPlayback, viewModel::updateEditorPlayhead, viewModel::updateTrimRange, viewModel::updateAspectRatio, viewModel::updateCropZoom,
          viewModel::updateCropOffset, viewModel::resetCrop, viewModel::toggleRuleOfThirds,
          defaultMuteAudio = settings.defaultMute,
          onExport = { viewModel.prepareExportFromEditor(); navController.navigate(KlyroRoutes.EXPORT) })
      }
      composable(KlyroRoutes.EXPORT) {
        ExportScreen(exportState, { navController.popBackStack() }, { navController.popBackStack(KlyroRoutes.HOME, false) },
          viewModel::startExport, viewModel::cancelExport, viewModel::markSavedToMoviesKlyro, viewModel::markShareTriggered)
      }
    }
    KlyroFloatingNavBar(
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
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
          KlyroQuickAction.IMPORT_LOCAL_MP4 -> navController.navigate(KlyroRoutes.LOCAL_EDITOR)
        }
      },
    )
  }
}
