package com.example.bulk

import java.util.Locale

data class BulkClipItem(
  val startMs: Long,
  val endMs: Long,
  val title: String,
  val muteAudio: Boolean,
  val sourceUrl: String? = null,
  val selected: Boolean = true,
) {
  val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

data class BulkClipParseResult(
  val sourceUrl: String?,
  val clips: List<BulkClipItem>,
)

object BulkClipParser {
  private val rangeRegex = Regex(
    """(?<![\d:])((?:\d{1,3}:)?\d{1,2}:\d{2})\s*[-–—]\s*((?:\d{1,3}:)?\d{1,2}:\d{2})(?![\d:])""",
  )
  private val urlRegex = Regex(
    """https?://(?:www\.)?(?:youtube\.com/watch\?[^\s|)>]+|youtu\.be/[^\s|)>]+|youtube\.com/(?:shorts|embed|live)/[^\s|)>]+)""",
    RegexOption.IGNORE_CASE,
  )

  fun parse(raw: String, fallbackUrl: String? = null): BulkClipParseResult {
    val sourceUrl = urlRegex.find(raw)?.value?.trimEnd('.', ',', ';', ')', ']')
      ?: fallbackUrl?.takeIf(String::isNotBlank)
    val lines = raw.lines()
    val byRange = linkedMapOf<Pair<Long, Long>, BulkClipItem>()
    lines.forEachIndexed { index, line ->
      rangeRegex.findAll(line).forEach { match ->
        val start = toMillis(match.groupValues[1]) ?: return@forEach
        val end = toMillis(match.groupValues[2]) ?: return@forEach
        if (end <= start) return@forEach
        val nextClipLine = (index + 1..lines.lastIndex).firstOrNull { rangeRegex.containsMatchIn(lines[it]) }
        val contextEnd = ((nextClipLine ?: (lines.lastIndex + 1)) - 1).coerceAtLeast(index)
        val context = lines.subList(index, contextEnd + 1).joinToString(" ")
        val title = extractTitle(context, line, byRange.size + 1)
        val mute = detectMute(context)
        val key = start to end
        val existing = byRange[key]
        byRange[key] = if (existing == null) {
          BulkClipItem(start, end, title, mute, sourceUrl)
        } else {
          existing.copy(
            title = chooseBetterTitle(existing.title, title),
            muteAudio = existing.muteAudio || mute,
            sourceUrl = existing.sourceUrl ?: sourceUrl,
          )
        }
      }
    }
    return BulkClipParseResult(sourceUrl, byRange.values.toList())
  }

  private fun toMillis(value: String): Long? {
    val parts = value.split(':').map { it.toLongOrNull() ?: return null }
    if (parts.size !in 2..3 || parts.last() !in 0L..59L) return null
    if (parts.size == 3 && parts[1] !in 0L..59L) return null
    val seconds = if (parts.size == 2) parts[0] * 60L + parts[1]
      else parts[0] * 3600L + parts[1] * 60L + parts[2]
    return seconds.takeIf { it >= 0L }?.times(1000L)
  }

  private fun detectMute(context: String): Boolean {
    val text = context.lowercase(Locale.ROOT)
    val mute = listOf("mute audio", "b-roll", "b roll", "muted", "phonk")
      .any(text::contains)
    val audio = listOf("clean audio", "tjr campaign", "spoken", "funny")
      .any(text::contains)
    return mute && !audio
  }

  private fun extractTitle(context: String, currentLine: String, fallback: Int): String {
    val summary = Regex("""(?:What Happens|The Moment)\s*:\s*([^|\n*]+)""", RegexOption.IGNORE_CASE)
      .find(context)?.groupValues?.getOrNull(1)?.trim()
    val hook = Regex("""Text Hooks?\s*:\s*["“]?([^|\n”"]+)""", RegexOption.IGNORE_CASE)
      .find(context)?.groupValues?.getOrNull(1)?.trim()
    val candidate = summary?.takeIf(String::isNotBlank)
      ?: hook?.takeIf(String::isNotBlank)
      ?: Regex("""(?:B-Roll|B Roll|Clip|TJR)\s*#?\d*\s*[:|—-]?\s*([^|*\n]+)""", RegexOption.IGNORE_CASE)
        .find(currentLine)?.groupValues?.getOrNull(1)?.trim()
      ?: currentLine.replace(Regex("""[*#|]"""), " ").trim()
    return candidate
      .replace(Regex("""\(\s*\d+\s*s\s*\)""", RegexOption.IGNORE_CASE), "")
      .replace(Regex("""\s+"""), " ")
      .trim(' ', '-', '–', '—', ':')
      .take(96)
      .ifBlank { "Clip $fallback" }
  }

  private fun chooseBetterTitle(first: String, second: String): String =
    when {
      first.startsWith("Clip ") && !second.startsWith("Clip ") -> second
      second.length > first.length && !second.startsWith("Clip ") -> second
      else -> first
    }
}
