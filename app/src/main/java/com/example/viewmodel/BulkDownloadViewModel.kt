package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bulk.BulkQueueInputProcessor
import com.example.bulk.YouTubeUrlValidator
import com.example.bulk.data.BulkDownloadDatabase
import com.example.bulk.data.BulkDownloadFormat
import com.example.bulk.data.BulkDownloadItem
import com.example.bulk.data.BulkDownloadRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BulkDownloadViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = BulkDownloadRepository(
    BulkDownloadDatabase.getInstance(application).bulkDownloadDao(),
  )

  val items: StateFlow<List<BulkDownloadItem>> =
    repository.observeAll().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  private val _feedback = MutableStateFlow<String?>(null)
  val feedback: StateFlow<String?> = _feedback.asStateFlow()

  fun addToQueue(rawText: String, format: BulkDownloadFormat) {
    viewModelScope.launch {
      val parsed = BulkQueueInputProcessor.parse(
        rawText = rawText,
        existingUrls = items.value.mapTo(mutableSetOf()) { it.url },
        isValid = YouTubeUrlValidator::isValid,
      )
      val pending = parsed.validUrls.map { url ->
        BulkDownloadItem(url = url, format = format)
      }
      val inserted = if (pending.isEmpty()) 0 else repository.insertAll(pending).count { it != -1L }
      _feedback.value = "$inserted added, ${parsed.invalidCount} invalid skipped"
    }
  }

  fun delete(id: String) {
    viewModelScope.launch { repository.deleteOne(id) }
  }

  fun clearFinished() {
    viewModelScope.launch { repository.clearFinished() }
  }

  fun dismissFeedback() {
    _feedback.value = null
  }
}
