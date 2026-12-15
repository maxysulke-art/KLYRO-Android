package com.example.bulk.data

import kotlinx.coroutines.flow.Flow

class BulkDownloadRepository(
  private val dao: BulkDownloadDao,
) {
  suspend fun insertAll(items: List<BulkDownloadItem>): List<Long> = dao.insertAll(items)

  fun observeAll(): Flow<List<BulkDownloadItem>> = dao.observeAll()

  suspend fun updateStatus(id: String, status: BulkDownloadStatus): Int =
    dao.updateStatus(id, status)

  suspend fun updateError(id: String, errorMessage: String?): Int =
    dao.updateError(id, errorMessage)

  suspend fun deleteOne(id: String): Int = dao.deleteOne(id)

  suspend fun clearFinished(): Int = dao.clearFinished()

  suspend fun getNextQueued(): BulkDownloadItem? = dao.getNextQueued()
}
