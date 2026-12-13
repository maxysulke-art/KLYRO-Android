package com.example.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AppearanceScreen
import com.example.ui.theme.KlyroColorMode
import com.example.ui.theme.KlyroVisualStyle
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocalVideoEditorScreen
import com.example.ui.screens.DownloaderScreen
import com.example.ui.screens.Mp4ImporterScreen
import com.example.ui.screens.YouTubePlannerScreen
import com.example.viewmodel.KlyroViewModel

object KlyroRoutes {
  const val HOME = "home"
  const val YOUTUBE_PLANNER = "youtube_planner"
  const val DOWNLOADER = "youtube_downloader"
  const val MP4_IMPORTER = "mp4_importer"
  const val LOCAL_EDITOR = "local_editor"
  const val EXPORT = "export"
  const val APPEARANCE = "appearance"
}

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
  val recentProjects by viewModel.recentProjects.collectAsStateWithLifecycle()
  val plannerState by viewModel.plannerState.collectAsStateWithLifecycle()
  val downloaderState by viewModel.downloaderState.collectAsStateWithLifecycle()
  val mp4State by viewModel.mp4State.collectAsStateWithLifecycle()
  val editorState by viewModel.editorState.collectAsStateWithLifecycle()
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()

  NavHost(
    navController = navController,
    startDestination = KlyroRoutes.HOME,
    modifier = modifier,
    enterTransition = {
      slideIntoContainer(
        AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(260),
      ) + fadeIn(animationSpec = tween(220))
    },
    exitTransition = {
      slideOutOfContainer(
        AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(260),
      ) + fadeOut(animationSpec = tween(180))
    },
    popEnterTransition = {
      slideIntoContainer(
        AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(260),
      ) + fadeIn(animationSpec = tween(220))
    },
    popExitTransition = {
      slideOutOfContainer(
        AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(260),
      ) + fadeOut(animationSpec = tween(180))
    },
  ) {
    composable(KlyroRoutes.HOME) {
      HomeScreen(
        recentProjects = recentProjects,
        onNavigateToYouTubePlanner = { navController.navigate(KlyroRoutes.YOUTUBE_PLANNER) },
        onNavigateToDownloader = { navController.navigate(KlyroRoutes.DOWNLOADER) },
        onNavigateToMp4Importer = { navController.navigate(KlyroRoutes.MP4_IMPORTER) },
        onNavigateToEditor = { navController.navigate(KlyroRoutes.LOCAL_EDITOR) },
        onOpenRecentProject = { project ->
          viewModel.openProjectInEditor(project)
          navController.navigate(KlyroRoutes.LOCAL_EDITOR)
        },
        onOpenAppearance = { navController.navigate(KlyroRoutes.APPEARANCE) },
      )
    }

    composable(KlyroRoutes.APPEARANCE) {
      AppearanceScreen(
        style = appearanceStyle,
        mode = appearanceMode,
        onStyleChange = onAppearanceStyleChange,
        onModeChange = onAppearanceModeChange,
        onBack = { navController.popBackStack() },
      )
    }

    composable(KlyroRoutes.YOUTUBE_PLANNER) {
      YouTubePlannerScreen(
        state = plannerState,
        onBack = { navController.popBackStack() },
        onUrlChange = viewModel::updatePlannerUrl,
        onStartChange = viewModel::updatePlannerStart,
        onEndChange = viewModel::updatePlannerEnd,
        onApplyPreset = viewModel::applyPlannerSamplePreset,
        onGenerateClipLink = viewModel::generateClipLink,
        onTogglePlayback = viewModel::togglePlannerPreviewPlayback,
        onSendToDownloader = {
          viewModel.sendClipToDownloader()
          navController.navigate(KlyroRoutes.DOWNLOADER)
        },
      )
    }

    composable(KlyroRoutes.DOWNLOADER) {
      DownloaderScreen(
        state = downloaderState,
        onBack = { navController.popBackStack() },
        onUrlChange = viewModel::updateDownloaderUrl,
        onSelectFormat = viewModel::selectDownloaderFormat,
        onLoadInfo = viewModel::fetchDownloaderInfo,
        onStartChange = viewModel::updateDownloaderStart,
        onEndChange = viewModel::updateDownloaderEnd,
        onStartDownload = viewModel::startDownloaderDownload,
        onCancelDownload = viewModel::cancelDownloaderDownload,
        onOpenInEditor = {
          viewModel.loadDownloaderResultIntoEditor()
          navController.navigate(KlyroRoutes.LOCAL_EDITOR)
        },
      )
    }

    composable(KlyroRoutes.MP4_IMPORTER) {
      Mp4ImporterScreen(
        state = mp4State,
        onBack = { navController.popBackStack() },
        onUrlChange = viewModel::updateMp4Url,
        onStartImport = viewModel::startMp4Import,
        onCancelImport = viewModel::cancelMp4Import,
        onOpenInEditor = {
          viewModel.loadMp4ResultIntoEditor()
          navController.navigate(KlyroRoutes.LOCAL_EDITOR)
        },
      )
    }

    composable(KlyroRoutes.LOCAL_EDITOR) {
      LocalVideoEditorScreen(
        state = editorState,
        onBack = { navController.popBackStack() },
        onDeviceVideoPicked = viewModel::onDeviceVideoPicked,
        onLoadSampleClip = viewModel::loadSampleClipInEditor,
        onTogglePlayback = viewModel::toggleEditorPlayback,
        onTrimChange = viewModel::updateTrimRange,
        onAspectRatioChange = viewModel::updateAspectRatio,
        onCropZoomChange = viewModel::updateCropZoom,
        onCropOffsetChange = viewModel::updateCropOffset,
        onResetCrop = viewModel::resetCrop,
        onToggleRuleOfThirds = viewModel::toggleRuleOfThirds,
        onExport = {
          viewModel.prepareExportFromEditor()
          navController.navigate(KlyroRoutes.EXPORT)
        },
      )
    }

    composable(KlyroRoutes.EXPORT) {
      ExportScreen(
        state = exportState,
        onBack = { navController.popBackStack() },
        onBackHome = {
          navController.popBackStack(KlyroRoutes.HOME, inclusive = false)
        },
        onRetryExport = viewModel::startSimulatedExport,
        onCancelExport = viewModel::cancelExport,
        onSaveToMovies = viewModel::markSavedToMoviesKlyro,
        onShareTriggered = viewModel::markShareTriggered,
      )
    }
  }
}
