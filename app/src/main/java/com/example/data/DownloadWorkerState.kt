package com.example.data

/** Pure helpers shared by the worker and UI so cancellation remains a terminal state. */
object DownloadWorkerState {
  fun terminalMessage(stateName: String): String = when (stateName) {
    "CANCELLED" -> "Download cancelled."
    "FAILED" -> "Download failed. Copy error details for diagnosis."
    "SUCCEEDED" -> "Download complete."
    else -> "Download " + stateName.lowercase() + "."
  }

  fun shouldPublishUpdate(lastUpdateAtMillis: Long, nowMillis: Long, intervalMillis: Long): Boolean =
    lastUpdateAtMillis == 0L || nowMillis - lastUpdateAtMillis >= intervalMillis
}
