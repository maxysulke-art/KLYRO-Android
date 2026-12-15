package com.example.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.CompletableFuture

data class VideoEditRequest(
  val sourceUri: Uri,
  val outputName: String,
  val trimStartMs: Long = 0L,
  val trimEndMs: Long,
  val mute: Boolean = false,
  val speed: Float = 1f,
  val verticalNineSixteen: Boolean = true,
  val verticalCrop: Boolean = true,
  val outputFolderName: String = "KLYRO",
)

data class VideoExportResult(
  val uri: Uri,
  val displayName: String,
)

@UnstableApi
class Media3VideoEditorEngine(context: Context) {
  private val appContext = context.applicationContext
  @Volatile private var activeTransformer: Transformer? = null

  suspend fun export(
    request: VideoEditRequest,
    onProgress: (Int) -> Unit = {},
  ): VideoExportResult = withContext(Dispatchers.Main.immediate) {
    require(request.trimStartMs >= 0L) { "Trim start cannot be negative." }
    require(request.trimEndMs > request.trimStartMs) { "Trim end must be after trim start." }
    require(request.speed in 0.25f..4f) { "Speed must be between 0.25x and 4x." }
    check(activeTransformer == null) { "An export is already running." }

    val safeName = request.outputName
      .substringAfterLast('/')
      .substringBeforeLast('.', request.outputName)
      .replace(Regex("[^A-Za-z0-9_-]"), "_")
      .ifBlank { "KLYRO_Export" } + ".mp4"
    val tempFile = File(appContext.cacheDir, "klyro_${System.nanoTime()}.mp4")
    val completion = CompletableFuture<Result<Unit>>()

    val mediaItem = MediaItem.Builder()
      .setUri(request.sourceUri)
      .setClippingConfiguration(
        MediaItem.ClippingConfiguration.Builder()
          .setStartPositionMs(request.trimStartMs)
          .setEndPositionMs(request.trimEndMs)
          .build(),
      )
      .build()

    val videoEffects = buildList {
      if (request.verticalNineSixteen) {
        add(
          Presentation.createForWidthAndHeight(
            1080,
            1920,
            if (request.verticalCrop) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP else Presentation.LAYOUT_SCALE_TO_FIT,
          ),
        )
      }
      if (request.speed != 1f) add(SpeedChangeEffect(request.speed))
    }
    val editedItem = EditedMediaItem.Builder(mediaItem)
      .setRemoveAudio(request.mute)
      .setEffects(Effects(emptyList(), videoEffects))
      .build()

    val transformer = Transformer.Builder(appContext)
      .addListener(object : Transformer.Listener {
        override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
          completion.complete(Result.success(Unit))
        }

        override fun onError(
          composition: androidx.media3.transformer.Composition,
          exportResult: ExportResult,
          exportException: ExportException,
        ) {
          completion.complete(Result.failure(exportException))
        }
      })
      .build()

    activeTransformer = transformer
    try {
      transformer.start(editedItem, tempFile.absolutePath)
      val progressHolder = ProgressHolder()
      while (!completion.isDone) {
        val state = transformer.getProgress(progressHolder)
        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
          onProgress(progressHolder.progress.coerceIn(0, 100))
        }
        delay(250L)
      }
      completion.get().getOrThrow()
      onProgress(100)
      withContext(Dispatchers.IO) {
        publishToMoviesKlyro(tempFile, safeName, request.outputFolderName)
      }
    } catch (error: Throwable) {
      if (error is kotlinx.coroutines.CancellationException) {
        transformer.cancel()
        throw error
      }
      throw (error.cause ?: error)
    } finally {
      activeTransformer = null
      tempFile.delete()
    }
  }

  fun cancel() {
    val transformer = activeTransformer ?: return
    if (Looper.myLooper() == Looper.getMainLooper()) {
      transformer.cancel()
    } else {
      Handler(Looper.getMainLooper()).post {
        if (activeTransformer === transformer) transformer.cancel()
      }
    }
  }

  private fun publishToMoviesKlyro(source: File, displayName: String, folderName: String): VideoExportResult {
    if (!source.isFile || source.length() <= 0L) {
      throw IOException("The rendered video is empty or missing.")
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      if (appContext.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
        throw IOException("Storage permission is required to save videos to Movies/KLYRO on Android 9 and below.")
      }
      val movies = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
      val safeFolder = folderName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "KLYRO" }
      val destinationDir = File(movies, safeFolder)
      if (!destinationDir.exists() && !destinationDir.mkdirs()) {
        throw IOException("Could not create the public Movies/$safeFolder folder.")
      }
      val destination = File(destinationDir, displayName)
      try {
        source.inputStream().use { input ->
          destination.outputStream().use { output -> input.copyTo(output) }
        }
        check(destination.isFile && destination.length() > 0L) {
          "The exported video could not be verified after saving."
        }
        MediaScannerConnection.scanFile(
          appContext,
          arrayOf(destination.absolutePath),
          arrayOf("video/mp4"),
          null,
        )
        return VideoExportResult(Uri.fromFile(destination), displayName)
      } catch (error: Throwable) {
        destination.delete()
        throw error
      }
    }
    val values = ContentValues().apply {
      put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
      put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
      put(
        MediaStore.Video.Media.RELATIVE_PATH,
        "${Environment.DIRECTORY_MOVIES}/${folderName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "KLYRO" }}",
      )
      put(MediaStore.Video.Media.IS_PENDING, 1)
    }
    val resolver = appContext.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
      ?: throw IOException("MediaStore could not create the output video.")
    try {
      resolver.openOutputStream(uri, "w")?.use { output ->
        source.inputStream().use { input -> input.copyTo(output) }
      } ?: throw IOException("MediaStore could not open the output video.")
      val completed = ContentValues().apply {
        put(MediaStore.Video.Media.IS_PENDING, 0)
      }
      check(resolver.update(uri, completed, null, null) == 1) {
        "MediaStore could not publish the output video."
      }
      val publishedSize = resolver.query(
        uri, arrayOf(MediaStore.Video.Media.SIZE), null, null, null,
      )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getLong(0) else 0L
      } ?: 0L
      check(publishedSize > 0L) {
        "MediaStore could not verify the published output video."
      }
      return VideoExportResult(uri, displayName)
    } catch (error: Throwable) {
      resolver.delete(uri, null, null)
      throw error
    }
  }
}
