package com.example.data

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi

/**
 * Turns a Planner time range into a standalone MP4 after Maglev has downloaded
 * the source. Normal Maglev downloads never pass through this class.
 */
class ClipProcessingManager(
    private val mediaRepository: MediaRepository
) {
    @OptIn(UnstableApi::class)
    suspend fun extractClip(
        sourceUri: Uri,
        startSeconds: Float,
        endSeconds: Float,
        onProgress: (Float) -> Unit
    ): ClipExportResult {
        require(startSeconds >= 0f && endSeconds > startSeconds) {
            "The selected clip range is invalid."
        }

        val metadata = mediaRepository.extractVideoMetadata(sourceUri)
        val durationSeconds = metadata.durationMs / 1000f
        require(durationSeconds > 0f) {
            "KLYRO could not read the source video's duration."
        }
        require(startSeconds < durationSeconds && endSeconds <= durationSeconds + 0.25f) {
            "The selected clip range is outside the source video's duration."
        }
        val safeStartMs = (startSeconds * 1000f).toLong().coerceAtLeast(0L)
        val safeEndMs = (endSeconds * 1000f).toLong().coerceAtMost(metadata.durationMs)
        require(safeEndMs > safeStartMs) {
            "The selected clip is too short to export."
        }

        val result = mediaRepository.exportClip(
            sourceUri = sourceUri,
            startMs = safeStartMs,
            endMs = safeEndMs,
            videoWidth = metadata.width,
            videoHeight = metadata.height,
            format = AspectFormat.ORIGINAL,
            panFraction = 0.5f,
            targetShortSide = minOf(metadata.width, metadata.height),
            onProgress = onProgress
        )
        check(result.file.exists() && result.file.length() > 0L) {
            "Clip processing did not produce a valid output file."
        }
        return result
    }
}
