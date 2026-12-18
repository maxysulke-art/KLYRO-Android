package com.example.data

import java.io.File

/** Converts YouTube VTT/SRT/JSON3 captions to plain text with a timestamp on every cue. */
object TranscriptFormatter {
  private val timestampPattern = Regex("^((?:\\d{1,2}:)?\\d{2}:\\d{2})[.,]\\d{3}\\s*-->")

  fun fromCaptionFile(file: File): String = fromCaptionFile(file.readText(Charsets.UTF_8))

  fun fromCaptionFile(source: String): String {
    val trimmed = source.trim()
    if (trimmed.isEmpty()) return ""
    val cues = if (trimmed.startsWith("{")) {
      runCatching { parseJson3(trimmed) }.getOrNull().orEmpty()
    } else {
      parseTextCaptions(trimmed)
    }
    return cues.mapNotNull { cue ->
      val text = cleanText(cue.text)
      text.takeIf { it.isNotBlank() }?.let { "[${cue.timestamp}] $it" }
    }.joinToString("\\n")
  }

  private data class Cue(val timestamp: String, val text: String)

  private fun parseTextCaptions(source: String): List<Cue> {
    val cues = mutableListOf<Cue>()
    var timestamp = "00:00"
    val text = mutableListOf<String>()
    fun flush() {
      val value = text.joinToString(" ").trim()
      if (value.isNotBlank()) cues += Cue(timestamp, value)
      text.clear()
    }

    source.replace("\\r", "").lines().forEach { raw ->
      val line = raw.trim()
      if (line.isEmpty() || line == "WEBVTT" || line.startsWith("NOTE") ||
        line.startsWith("Kind:") || line.startsWith("Language:") ||
        line.matches(Regex("\\d+")) || line.startsWith("STYLE") || line.startsWith("REGION")
      ) return@forEach

      val match = timestampPattern.find(line)
      when {
        match != null -> {
          flush()
          timestamp = formatTimestamp(match.groupValues[1])
        }
        line.contains("-->") -> flush()
        else -> text += line
      }
    }
    flush()
    return cues
  }

  private fun parseJson3(json: String): List<Cue> {
    val eventPattern = Regex("""\\{\\s*"tStartMs"\\s*:\\s*(\\d+).*?"segs"\\s*:\\s*\\[(.*?)\\]\\s*\\}""", RegexOption.DOT_MATCHES_ALL)
    val segmentPattern = Regex(""""utf8"\\s*:\\s*"((?:\\\\.|[^"\\\\])*)"""")
    return eventPattern.findAll(json).mapNotNull { event ->
      val seconds = (event.groupValues[1].toLongOrNull()?.div(1000L) ?: 0L).coerceAtLeast(0L)
      val text = buildString {
        segmentPattern.findAll(event.groupValues[2]).forEach {
          append(decodeJsonString(it.groupValues[1]))
        }
      }.trim()
      text.takeIf { it.isNotBlank() }?.let { Cue(formatSeconds(seconds), it) }
    }.toList()
  }

  private fun cleanText(value: String): String =
    value.replace(Regex("<[^>]+>"), "")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&nbsp;", " ")
      .replace(Regex("\\s+"), " ")
      .trim()

  private fun decodeJsonString(value: String): String {
    val unicodeDecoded = Regex("""\\\\u([0-9a-fA-F]{4})""").replace(value) {
      it.groupValues[1].toInt(16).toChar().toString()
    }
    return unicodeDecoded.replace("\\\\n", "\\n").replace("\\\\r", "\\r")
      .replace("\\\\t", "\\t").replace("\\\\\"", "\"").replace("\\\\\\\\", "\\\\")
  }

  private fun formatTimestamp(value: String): String {
    val parts = value.split(":").mapNotNull { it.toIntOrNull() }
    val hours = if (parts.size == 3) parts[0] else 0
    val minutes = if (parts.size == 3) parts[1] else parts[0]
    val seconds = parts.last()
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
  }

  private fun formatSeconds(total: Long): String {
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
  }
}
