package com.example.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.Presentation
import androidx.media3.common.Effect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MediaRepository(private val context: Context) {
    private val exportTimeoutMs = 30L * 60L * 1000L

    suspend fun downloadDirectMp4(
        rawUrl: String,
        onProgress: (Float?) -> Unit
    ): File = withContext(Dispatchers.IO) {
        var currentUrl = rawUrl.trim()
        var connection: HttpURLConnection? = null
        var redirects = 0

        try {
            while (redirects < 5) {
                val url = URL(currentUrl)
                if (!url.protocol.equals("https", ignoreCase = true)) {
                    throw IOException("The MP4 link must remain on a secure HTTPS connection.")
                }
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "KLYRO/1.0 (Android)")
                }
                connection = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    connection = null
                    if (location.isNullOrBlank()) {
                        throw IOException("Redirect without location header (HTTP $code)")
                    }
                    currentUrl = URL(url, location).toString()
                    redirects++
                    continue
                }
                break
            }

            val conn = connection ?: throw IOException("Too many redirects.")
            val statusCode = conn.responseCode
            if (statusCode !in 200..299) {
                throw IOException("HTTP $statusCode")
            }

            val contentType = (conn.contentType ?: "").substringBefore(';').trim().lowercase(Locale.US)
            val pathLower = URL(currentUrl).path.lowercase(Locale.US)
            val queryLower = URL(currentUrl).query.orEmpty().lowercase(Locale.US)
            val looksLikeMp4 = pathLower.endsWith(".mp4") || queryLower.contains(".mp4")
            val isMp4Mime = contentType == "video/mp4" ||
                contentType == "application/mp4" ||
                contentType == "video/x-m4v"
            val isGenericMp4 = looksLikeMp4 &&
                (contentType.isBlank() || contentType == "application/octet-stream")
            if (!isMp4Mime && !isGenericMp4) {
                throw IOException("The link did not return an MP4 video file.")
            }

            val totalBytes = conn.contentLengthLong
            val outFile = File(context.cacheDir, "authorized_${System.currentTimeMillis()}.mp4")
            var completed = false
            try {
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (!isActive) throw CancellationException("MP4 download cancelled.")
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            } else {
                                onProgress(null)
                            }
                        }
                        output.fd.sync()
                    }
                }
                if (outFile.length() == 0L) throw IOException("Downloaded file is empty.")
                if (totalBytes > 0L && downloaded != totalBytes) {
                    throw IOException("The MP4 download ended early. Retry on a stable connection.")
                }
                completed = true
                outFile
            } finally {
                if (!completed) outFile.delete()
            }
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun extractVideoMetadata(uri: Uri): VideoMetadata = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.takeIf { it > 0L }
                ?: throw IOException("KLYRO could not read the video's duration.")
            val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()?.takeIf { it > 0 }
                ?: throw IOException("KLYRO could not read the video's width.")
            val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()?.takeIf { it > 0 }
                ?: throw IOException("KLYRO could not read the video's height.")
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val (displayW, displayH) = if (rotation == 90 || rotation == 270) {
                rawHeight to rawWidth
            } else {
                rawWidth to rawHeight
            }

            val name = resolveDisplayName(uri)
            VideoMetadata(
                uri = uri,
                displayName = name,
                durationMs = durationMs,
                width = displayW.coerceAtLeast(1),
                height = displayH.coerceAtLeast(1)
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        if (uri.scheme == "file") {
            return File(uri.path.orEmpty()).name.ifBlank { "authorized-video.mp4" }
        }
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val value = cursor.getString(index)
                    if (!value.isNullOrBlank()) return value
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "authorized-video.mp4" }
            ?: "authorized-video.mp4"
    }

    fun calculateNormalizedCrop(
        videoWidth: Int,
        videoHeight: Int,
        format: AspectFormat,
        panFraction: Float,
        cropZoom: Float = 1f,
        offsetX: Float = 0f,
        offsetY: Float = 0f
    ): CropRectNormalized? {
        if (videoWidth <= 0 || videoHeight <= 0) return null
        val srcRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val targetRatio = format.ratio
        val p = panFraction.coerceIn(0f, 1f)

        var left = -1f
        var right = 1f
        var bottom = -1f
        var top = 1f

        if (targetRatio != null) {
            if (srcRatio > targetRatio) {
                val cropWidthFraction = (targetRatio / srcRatio).coerceIn(0.05f, 1f)
                val ndcWidth = 2f * cropWidthFraction
                left = (-1f + (2f - ndcWidth) * p).coerceIn(-1f, 1f - ndcWidth)
                right = (left + ndcWidth).coerceIn(-1f, 1f)
            } else {
                val cropHeightFraction = (srcRatio / targetRatio).coerceIn(0.05f, 1f)
                val ndcHeight = 2f * cropHeightFraction
                top = (1f - (2f - ndcHeight) * p).coerceIn(-1f + ndcHeight, 1f)
                bottom = (top - ndcHeight).coerceIn(-1f, 1f)
            }
        }

        val zoom = cropZoom.coerceIn(1f, 3f)
        if (zoom <= 1.001f && targetRatio == null) return null
        val width = ((right - left) / zoom).coerceIn(0.05f, 2f)
        val height = ((top - bottom) / zoom).coerceIn(0.05f, 2f)
        val baseCenterX = (left + right) / 2f
        val baseCenterY = (bottom + top) / 2f
        val centerX = (baseCenterX - offsetX.coerceIn(-1f, 1f) * (1f - width / 2f))
            .coerceIn(-1f + width / 2f, 1f - width / 2f)
        val centerY = (baseCenterY - offsetY.coerceIn(-1f, 1f) * (1f - height / 2f))
            .coerceIn(-1f + height / 2f, 1f - height / 2f)

        return CropRectNormalized(
            left = centerX - width / 2f,
            right = centerX + width / 2f,
            bottom = centerY - height / 2f,
            top = centerY + height / 2f
        )
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    suspend fun exportClip(
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        videoWidth: Int,
        videoHeight: Int,
        format: AspectFormat,
        panFraction: Float,
        cropZoom: Float = 1f,
        cropOffsetX: Float = 0f,
        cropOffsetY: Float = 0f,
        targetShortSide: Int = 1080,
        onProgress: (Float) -> Unit
    ): ClipExportResult = withContext(Dispatchers.Main) {
        val fileName = "clip-${System.currentTimeMillis()}.mp4"
        val outFile = File(context.cacheDir, fileName)
        if (outFile.exists()) outFile.delete()

        val clippingConfig = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(startMs.coerceAtLeast(0L))
            .setEndPositionMs(endMs.coerceAtLeast(startMs + 100L))
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(sourceUri)
            .setClippingConfiguration(clippingConfig)
            .build()

        val cropRect = calculateNormalizedCrop(videoWidth, videoHeight, format, panFraction, cropZoom, cropOffsetX, cropOffsetY)
        val sourceCropWidth = if (cropRect != null) videoWidth * ((cropRect.right - cropRect.left) / 2f) else videoWidth.toFloat()
        val sourceCropHeight = if (cropRect != null) videoHeight * ((cropRect.top - cropRect.bottom) / 2f) else videoHeight.toFloat()
        val sourceShortSide = minOf(sourceCropWidth, sourceCropHeight).toInt().coerceAtLeast(2)
        val outputShortSide = targetShortSide.coerceAtLeast(2).coerceAtMost(sourceShortSide)
        val outputRatio = format.ratio ?: (videoWidth.toFloat() / videoHeight.coerceAtLeast(1))
        fun evenDimension(value: Float): Int {
            val rounded = value.toInt().coerceAtLeast(2)
            return (rounded - rounded % 2).coerceAtLeast(2)
        }
        val outputWidth = if (outputRatio >= 1f) {
            evenDimension(outputShortSide * outputRatio)
        } else {
            evenDimension(outputShortSide.toFloat())
        }
        val outputHeight = if (outputRatio >= 1f) {
            evenDimension(outputShortSide.toFloat())
        } else {
            evenDimension(outputShortSide / outputRatio)
        }
        val videoEffects = mutableListOf<Effect>()
        if (cropRect != null) {
            videoEffects.add(Crop(cropRect.left, cropRect.right, cropRect.bottom, cropRect.top))
        }
        videoEffects.add(
            Presentation.createForWidthAndHeight(
                outputWidth,
                outputHeight,
                Presentation.LAYOUT_SCALE_TO_FIT
            )
        )

        val editedMediaItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()

        withTimeout(exportTimeoutMs) {
            suspendCancellableCoroutine { continuation ->
            var finished = false
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (finished) return
                        if (!outFile.isFile || outFile.length() <= 0L) {
                            finished = true
                            continuation.resumeWithException(IOException("Media3 completed without producing a valid video file."))
                            return
                        }
                        finished = true
                        onProgress(1f)
                        continuation.resume(
                            ClipExportResult(
                                file = outFile,
                                fileName = fileName,
                                fileSizeBytes = outFile.length(),
                                width = outputWidth,
                                height = outputHeight
                            )
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        if (finished) return
                        finished = true
                        outFile.delete()
                        continuation.resumeWithException(exportException)
                    }
                })
                .build()

            continuation.invokeOnCancellation {
                finished = true
                transformer.cancel()
                outFile.delete()
            }

            try {
                transformer.start(editedMediaItem, outFile.absolutePath)
            } catch (failure: Throwable) {
                finished = true
                outFile.delete()
                continuation.resumeWithException(failure)
                return@suspendCancellableCoroutine
            }

            val progressHolder = ProgressHolder()
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val pollRunnable = object : Runnable {
                override fun run() {
                    if (finished) return
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    if (!finished) {
                        handler.postDelayed(this, 150L)
                    }
                }
            }
            handler.post(pollRunnable)
            }
        }
    }

    suspend fun saveClipToGallery(sourceFile: File, fileName: String): String = withContext(Dispatchers.IO) {
        if (!sourceFile.isFile || sourceFile.length() <= 0L) {
            throw IOException("Exported video file is missing or empty.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/KLYRO"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create MediaStore entry.")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IOException("Could not open MediaStore output stream.")

                val completedValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                if (resolver.update(uri, completedValues, null, null) <= 0) {
                    throw IOException("The video was copied, but Android could not finalize it in the gallery.")
                }
                "Saved $fileName to Movies/KLYRO."
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val moviesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "KLYRO"
            )
            if (!moviesDir.exists() && !moviesDir.mkdirs()) {
                throw IOException("Could not create Movies/KLYRO.")
            }
            val destFile = File(moviesDir, fileName)
            try {
                sourceFile.copyTo(destFile, overwrite = true)
            } catch (failure: Exception) {
                destFile.delete()
                throw failure
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf("video/mp4"),
                null
            )
            "Saved $fileName to Movies/KLYRO."
        }
    }
}
