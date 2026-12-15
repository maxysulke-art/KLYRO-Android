package com.example.model

import java.util.Locale

object DownloadMetrics {
  fun parseTimeSeconds(value: String): Long? {
    val input = value.trim()
    if (input.isEmpty()) return null
    val parts = input.split(":")
    if (parts.size !in 1..3) return null
    return try {
      val numbers = parts.map { it.toLong() }
      if (numbers.any { it < 0 }) return null
      when (numbers.size) {
        1 -> numbers[0]
        2 -> {
          if (numbers[1] >= 60) return null
          numbers[0] * 60 + numbers[1]
        }
        else -> {
          if (numbers[1] >= 60 || numbers[2] >= 60) return null
          numbers[0] * 3600 + numbers[1] * 60 + numbers[2]
        }
      }
    } catch (_: NumberFormatException) {
      null
    }
  }

  fun toYtDlpTime(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val remainder = safe % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, remainder)
  }

  fun averageMegabytesPerSecond(bytes: Long, elapsedMillis: Long): Double {
    if (bytes <= 0 || elapsedMillis <= 0) return 0.0
    return bytes.toDouble() / (1024.0 * 1024.0) / (elapsedMillis.toDouble() / 1000.0)
  }
}
