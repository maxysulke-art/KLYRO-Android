package com.example.data

import java.io.File

data class TranscriptFormatOptions(
  val includeTimestamps: Boolean = true,
  val mergeParagraphs: Boolean = false,
  val keepSoundTags: Boolean = true,
  val keepCensoredPlaceholders: Boolean = true
)

object TranscriptFormatter {
  private val timestampPattern = Regex("^((?:\\d{1,2}:)?\\d{2}:\\d{2})[.,]\\d{3}\\s*-->")
  private val tagPattern = Regex("<[^>]+>")
  private val soundTagPattern = Regex("(?i)\\[(?:music|laughter|laughing|cheering|screaming|applause|noise|inaudible)\\]")
  private val censoredPattern = Regex("\\[\\s*_+\\s*\\]")

  fun fromCaptionFile(file: File): String = fromCaptionFile(file.readText(Charsets.UTF_8))
  fun fromCaptionFile(source: String): String = fromCaptionFile(source, TranscriptFormatOptions())

  fun fromCaptionFile(source: String, options: TranscriptFormatOptions): String {
    val trimmed = source.trim()
    if (trimmed.isEmpty()) return ""
    val jsonCues = if (trimmed.startsWith("{")) runCatching { parseJson3(trimmed) }.getOrNull() else null
    val cues = jsonCues?.takeIf { it.isNotEmpty() } ?: parseTextCaptions(trimmed)
    // Keep formatting linear in caption count. Rolling-overlap deduplication repeatedly
    // split and compared growing cue strings, which became quadratic on long transcripts.
    var previousCueHadSpeakerMarker = false
    val cleaned = cues.mapNotNull { cue ->
      val cleanedText = cleanText(cue.text, options)
      if (cleanedText.isBlank()) return@mapNotNull null
      val hasSpeakerMarker = cleanedText.startsWith(">>")
      val displayText = if (hasSpeakerMarker && previousCueHadSpeakerMarker) {
        cleanedText.removePrefix(">>").trimStart()
      } else cleanedText
      previousCueHadSpeakerMarker = hasSpeakerMarker
      cue.copy(text = displayText)
    }
    if (cleaned.isEmpty()) return ""
    return if (options.mergeParagraphs) {
      cleaned.joinToString(" ") { cue ->
        if (options.includeTimestamps) "[${cue.timestamp}] ${cue.text}" else cue.text
      }.replace(Regex("\\s+"), " ").trim()
    } else {
      cleaned.joinToString("\n") { cue ->
        if (options.includeTimestamps) "[" + cue.timestamp + "] " + cue.text else cue.text
      }
    }
  }

  private data class Cue(val timestamp: String, val text: String)

  private fun parseTextCaptions(source: String): List<Cue> {
    val output = mutableListOf<Cue>()
    var timestamp = "00:00"
    val text = mutableListOf<String>()
    fun flush() {
      val value = text.joinToString(" ").trim()
      if (value.isNotBlank()) output += Cue(timestamp, value)
      text.clear()
    }
    source.replace("\r", "").lines().forEach { raw ->
      val line = raw.trim()
      if (line.isEmpty() || line == "WEBVTT" || line.startsWith("NOTE") ||
        line.startsWith("Kind:") || line.startsWith("Language:") ||
        line.matches(Regex("\\d+")) || line.startsWith("STYLE") || line.startsWith("REGION")
      ) return@forEach
      val match = timestampPattern.find(line)
      if (match != null) { flush(); timestamp = formatTimestamp(match.groupValues[1]) }
      else if (line.contains("-->")) flush()
      else text += line
    }
    flush()
    return output
  }

  private fun parseJson3(json: String): List<Cue> {
    val eventPattern = Regex("""\{\s*"tStartMs"\s*:\s*(\d+).*?"segs"\s*:\s*\[(.*?)\]\s*\}""", RegexOption.DOT_MATCHES_ALL)
    val segmentPattern = Regex(""""utf8"\s*:\s*"((?:\\.|[^"\\])*)"""")
    return eventPattern.findAll(json).mapNotNull { event ->
      val seconds = (event.groupValues[1].toLongOrNull()?.div(1000L) ?: 0L).coerceAtLeast(0L)
      val text = buildString {
        segmentPattern.findAll(event.groupValues[2]).forEach { append(decodeJsonString(it.groupValues[1])) }
      }.trim()
      text.takeIf { it.isNotBlank() }?.let { Cue(formatSeconds(seconds), it) }
    }.toList()
  }

  private fun collapseRollingLines(cues: List<Cue>): List<Cue> {
    val result = mutableListOf<Cue>()
    for (cue in cues) {
      val current = normalizeSpeaker(cue.text)
      if (current.isBlank()) continue
      if (result.isEmpty()) { result += cue.copy(text = current); continue }
      val previous = result.last()
      val old = previous.text
      val oldBody = old.removePrefix(">>").trim()
      val newBody = current.removePrefix(">>").trim()
      when {
        old.equals(current, ignoreCase = true) -> Unit
        newBody.startsWith(oldBody, ignoreCase = true) && oldBody.isNotBlank() ->
          result[result.lastIndex] = previous.copy(text = current)
        oldBody.startsWith(newBody, ignoreCase = true) && newBody.isNotBlank() -> Unit
        else -> {
          val overlap = longestWordOverlap(oldBody, newBody)
          val suffix = newBody.split(Regex("\\s+")).drop(overlap).joinToString(" ")
          val merged = if (overlap > 0) (oldBody + if (suffix.isBlank()) "" else " " + suffix).trim() else newBody
          val speaker = if (current.startsWith(">>") && !old.startsWith(">>")) ">> " else ""
          result += cue.copy(text = speaker + merged)
        }
      }
    }
    return result
  }

  private fun longestWordOverlap(left: String, right: String): Int {
    val a = left.split(Regex("\\s+")).filter(String::isNotBlank)
    val b = right.split(Regex("\\s+")).filter(String::isNotBlank)
    for (count in minOf(a.size, b.size) downTo 1) {
      if (a.takeLast(count).joinToString(" ").equals(b.take(count).joinToString(" "), true)) return count
    }
    return 0
  }

  private fun normalizeSpeaker(value: String): String {
    val body = value.replace(Regex("^(?:\\s*>>\\s*)+"), "").trim()
    return if (value.trimStart().startsWith(">>")) ">> " + body else body
  }

  private fun cleanText(value: String, options: TranscriptFormatOptions): String {
    var text = tagPattern.replace(value, "").replace("&amp;", "&").replace("&lt;", "<")
      .replace("&gt;", ">").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()
    if (!options.keepSoundTags) text = soundTagPattern.replace(text, "").replace(Regex("\\s+"), " ").trim()
    if (!options.keepCensoredPlaceholders) text = censoredPattern.replace(text, "").replace(Regex("\\s+"), " ").trim()
    return normalizeSpeaker(text)
  }

  private fun decodeJsonString(value: String): String {
    val unicodeDecoded = Regex("""\\u([0-9a-fA-F]{4})""").replace(value) {
      it.groupValues[1].toInt(16).toChar().toString()
    }
    return unicodeDecoded.replace("\\n", "\n").replace("\\r", "\r")
      .replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\")
  }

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
