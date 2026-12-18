package com.example.data

import java.net.URI

/** Sanitizes common pasted YouTube URL fragments before yt-dlp is invoked. */
object YouTubeUrlNormalizer {
  fun normalize(input: String): String {
    var value = input.trim()
    value = value.trim { it.isWhitespace() || it in charArrayOf('\\'', '"', '`', ',', ';', '.', ')', ']', '>') }
    value = value.removePrefix("://")
    if (value.startsWith("youtu.be/", true)) value = "https://$value"
    else if (value.startsWith("www.youtube.com/", true) || value.startsWith("m.youtube.com/", true) ||
      value.startsWith("youtube.com/", true)) value = "https://$value"
    else if (value.startsWith("youtube.com", true) && !value.contains("://")) value = "https://$value"

    val uri = runCatching { URI(value) }.getOrElse { throw IllegalArgumentException("Enter a valid YouTube video URL.") }
    val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.")
    if (host !in setOf("youtube.com", "youtu.be")) {
      throw IllegalArgumentException("Only YouTube video links are supported.")
    }
    val id = when (host) {
      "youtu.be" -> uri.path.orEmpty().trim('/').substringBefore('/').takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,}")) }
      else -> {
        val queryId = uri.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("v=") }?.substringAfter("v=")
        queryId?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,}")) }
          ?: Regex("^/(?:shorts|embed)/([A-Za-z0-9_-]{6,})").find(uri.path.orEmpty())?.groupValues?.get(1)
      }
    }
    return id?.let { "https://www.youtube.com/watch?v=$it" }
      ?: throw IllegalArgumentException("This YouTube link does not contain a valid video ID.")
  }
}
