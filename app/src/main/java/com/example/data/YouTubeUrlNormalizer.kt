package com.example.data

import java.net.URI

/** Sanitizes common pasted YouTube URL fragments before yt-dlp is invoked. */
object YouTubeUrlNormalizer {
  fun normalize(input: String): String {
    var value = input.trim()
    val edgePunctuation = { ch: Char ->
      ch.isWhitespace() || ch == 39.toChar() || ch == 34.toChar() || ch == 96.toChar() ||
        ch == ',' || ch == ';' || ch == '.' || ch == ')' || ch == ']' || ch == '>'
    }
    value = value.trim(edgePunctuation)
    while (value.startsWith("://")) value = value.removePrefix("://").trimStart()
    value = value.trim(edgePunctuation)
    when {
      value.startsWith("youtu.be/", ignoreCase = true) -> value = "https://$value"
      value.startsWith("www.youtube.com/", ignoreCase = true) ||
        value.startsWith("m.youtube.com/", ignoreCase = true) ||
        value.startsWith("youtube.com/", ignoreCase = true) -> value = "https://$value"
    }

    val uri = runCatching { URI(value) }
      .getOrElse { throw IllegalArgumentException("Enter a valid YouTube video URL.") }
    val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.")
    require(host == "youtube.com" || host == "youtu.be") {
      "Only YouTube video links are supported."
    }
    val id = if (host == "youtu.be") {
      uri.path.orEmpty().trim('/').substringBefore('/').takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,}")) }
    } else {
      val queryId = uri.rawQuery.orEmpty().split('&')
        .firstOrNull { it.startsWith("v=") }?.substringAfter("v=")
      queryId?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,}")) }
        ?: Regex("^/(?:shorts|embed)/([A-Za-z0-9_-]{6,})")
          .find(uri.path.orEmpty())?.groupValues?.get(1)
    }
    return id?.let { "https://www.youtube.com/watch?v=$it" }
      ?: throw IllegalArgumentException("This YouTube link does not contain a valid video ID.")
  }
}
