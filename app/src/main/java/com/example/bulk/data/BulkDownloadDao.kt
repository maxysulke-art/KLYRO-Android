package com.example.bulk.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BulkDownloadDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAll(items: List<BulkDownloadItem>): List<Long>

  @Query("SELECT * FROM bulk_download_items ORDER BY createdAt ASC")
  fun observeAll(): Flow<List<BulkDownloadItem>>

  @Query("UPDATE bulk_download_items SET status = :status WHERE id = :id")
  suspend fun updateStatus(id: String, status: BulkDownloadStatus): Int

  @Query("UPDATE bulk_download_items SET errorMessage = :errorMessage WHERE id = :id")
  suspend fun updateError(id: String, errorMessage: String?): Int

  @Query("DELETE FROM bulk_download_items WHERE id = :id")
  suspend fun deleteOne(id: String): Int

  @Query("DELETE FROM bulk_download_items WHERE status IN ('DONE', 'FAILED')")
  suspend fun clearFinished(): Int

  @Query("SELECT * FROM bulk_download_items WHERE status = 'QUEUED' ORDER BY createdAt ASC LIMIT 1")
  suspend fun getNextQueued(): BulkDownloadItem?
}
