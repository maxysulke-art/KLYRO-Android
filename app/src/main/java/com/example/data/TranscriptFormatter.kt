package com.example.data

import java.io.File

/** Converts WebVTT/SRT/YouTube JSON3 caption data into timestamped plain text. */
object TranscriptFormatter {
  private val timestampPattern = Regex("^((?:\\d{1,2}:)?\\d{2}:\\d{2})[.,]\\d{3}\\s*-->")
  private val tagPattern = Regex("<[^>]+>")

  fun fromCaptionFile(file: File): String = fromCaptionFile(file.readText(Charsets.UTF_8))

  fun fromCaptionFile(source: String): String {
    val trimmed = source.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("{")) {
      runCatching { fromJson3(trimmed) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
    }
    val lines = trimmed.replace("\r", "").lines()
    val output = mutableListOf<String>()
    var currentTimestamp: String? = null
    val cueText = mutableListOf<String>()

    fun flush() {
      val text = cleanText(cueText.joinToString(" "))
      if (text.isNotBlank()) {
        val line = "[${currentTimestamp ?: "00:00"}] $text"
        if (output.lastOrNull()?.substringAfter("] ") != text) output += line
      }
      cueText.clear()
      currentTimestamp = null
    }

    for (line in lines) {
      val value = line.trim()
      if (value.isEmpty() || value == "WEBVTT" || value.startsWith("NOTE") ||
        value.startsWith("Kind:") || value.startsWith("Language:") ||
        value.matches(Regex("\\d+")) || value.startsWith("STYLE") || value.startsWith("REGION")
      ) continue
      val match = timestampPattern.find(value)
      if (match != null) {
        flush()
        currentTimestamp = formatTimestamp(match.groupValues[1])
      } else if (value.contains("-->")) {
        flush()
      } else {
        cueText += value
      }
    }
    flush()
    return output.joinToString("\n")
  }

  private fun fromJson3(json: String): String {
    val eventPattern = Regex("""\{\s*"tStartMs"\s*:\s*(\d+).*?"segs"\s*:\s*\[(.*?)\]\s*\}""", RegexOption.DOT_MATCHES_ALL)
    val segmentPattern = Regex(""""utf8"\s*:\s*"((?:\\.|[^"\\])*)"""")
    val output = mutableListOf<String>()
    for (event in eventPattern.findAll(json)) {
      val seconds = (event.groupValues[1].toLongOrNull()?.div(1000L) ?: 0L).coerceAtLeast(0L)
      val text = buildString {
        for (segment in segmentPattern.findAll(event.groupValues[2])) {
          append(decodeJsonString(segment.groupValues[1]))
        }
      }.trim()
      if (text.isBlank()) continue
      val cleaned = cleanText(text)
      val line = "[" + formatSeconds(seconds) + "] " + cleaned
      if (output.lastOrNull()?.substringAfter("] ") != cleaned) output += line
    }
    return output.joinToString("\n")
  }

  private fun decodeJsonString(value: String): String {
    val unicodeDecoded = Regex("""\\u([0-9a-fA-F]{4})""").replace(value) { match ->
      match.groupValues[1].toInt(16).toChar().toString()
    }
    return unicodeDecoded.replace("\\n", "\n").replace("\\r", "\r")
      .replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\")
  }

  private fun cleanText(value: String): String =
    tagPattern.replace(value, "").replace("&amp;", "&").replace("&lt;", "<")
      .replace("&gt;", ">").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()

  private fun formatTimestamp(value: String): String {
    val parts = value.split(":").mapNotNull { it.toIntOrNull() }
    val h = if (parts.size == 3) parts[0] else 0
    val m = if (parts.size == 3) parts[1] else parts[0]
    val s = parts.last()
    return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
  }

  private fun formatSeconds(total: Long): String {
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
  }
}
