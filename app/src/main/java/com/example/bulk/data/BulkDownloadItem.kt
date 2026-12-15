package com.example.bulk.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class BulkDownloadFormat {
  MP4_1080,
  MP4_720,
  AUDIO_M4A,
}

enum class BulkDownloadStatus {
  QUEUED,
  DOWNLOADING,
  DONE,
  FAILED,
}

@Entity(
  tableName = "bulk_download_items",
  indices = [Index(value = ["status", "createdAt"])],
)
data class BulkDownloadItem(
  @PrimaryKey
  val id: String = UUID.randomUUID().toString(),
  val url: String,
  val format: BulkDownloadFormat,
  val status: BulkDownloadStatus = BulkDownloadStatus.QUEUED,
  val errorMessage: String? = null,
  val outputPath: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)
