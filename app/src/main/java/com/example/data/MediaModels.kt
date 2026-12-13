package com.example.data

import android.net.Uri
import java.io.File

enum class AspectFormat(
    val label: String,
    val ratio: Float?
) {
    ORIGINAL("Original", null),
    RATIO_9_16("9:16", 9f / 16f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_1_1("1:1", 1f),
    RATIO_4_5("4:5", 4f / 5f)
}

data class VideoMetadata(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

data class CropRectNormalized(
    val left: Float,
    val right: Float,
    val bottom: Float,
    val top: Float
)

data class ClipExportResult(
    val file: File,
    val fileName: String,
    val fileSizeBytes: Long,
    val width: Int = 0,
    val height: Int = 0
)
