package com.example.model

data class ClipSpec(
  val url: String,
  val startSeconds: Long,
  val endSeconds: Long,
  val audioMode: String,
  val label: String,
  val selected: Boolean = true
)

data class ClipParseResult(val clips: List<ClipSpec>, val errors: List<String>)

object ClipLineParser {
  fun parse(source: String): ClipParseResult {
    val clips = mutableListOf<ClipSpec>()
    val errors = mutableListOf<String>()
    source.lineSequence().forEachIndexed { index, raw ->
      val line = raw.trim()
      if (line.isEmpty()) return@forEachIndexed
      val parts = line.split("|").map(String::trim)
      if (parts.size != 5) {
        errors += "Line ${index + 1}: expected URL | start | end | MUTE or KEEP | label."
        return@forEachIndexed
      }
      val (url, startText, endText, modeText, label) = parts
      val hostOk = runCatching {
        val uri = java.net.URI(url)
        uri.scheme in setOf("https", "http") &&
          (uri.host == "youtu.be" || uri.host == "youtube.com" ||
            uri.host?.endsWith(".youtube.com") == true ||
            uri.host == "www.youtube-nocookie.com")
      }.getOrDefault(false)
      val start = parseTime(startText)
      val end = parseTime(endText)
      val mode = modeText.uppercase()
      when {
        !hostOk -> errors += "Line ${index + 1}: enter a valid YouTube video or Shorts URL."
        start == null || end == null || end <= start ->
          errors += "Line ${index + 1}: timestamps must be valid and end must be after start."
        mode !in setOf("MUTE", "KEEP") ->
          errors += "Line ${index + 1}: audio mode must be MUTE or KEEP."
        label.isBlank() -> errors += "Line ${index + 1}: add a clip label."
        else -> clips += ClipSpec(url, start, end, mode, label)
      }
    }
    return ClipParseResult(clips, errors)
  }

  fun parseTime(value: String): Long? {
    val pieces = value.trim().split(":")
    if (pieces.size !in 2..3 || pieces.any { it.isEmpty() }) return null
    val values = pieces.map { it.toLongOrNull() ?: return null }
    if (values.any { it < 0 } || values.last() >= 60) return null
    if (values.size == 3 && values[1] >= 60) return null
    return if (values.size == 2) values[0] * 60 + values[1]
    else values[0] * 3600 + values[1] * 60 + values[2]
  }
}
