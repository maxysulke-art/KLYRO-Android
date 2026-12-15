package com.example.bulk

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Validates direct YouTube video, Shorts, and youtu.be URLs.
 *
 * This validator intentionally does not accept channel, playlist, search, or arbitrary
 * third-party URLs.
 */
object YouTubeUrlValidator {
  private val videoIdPattern = Regex("^[A-Za-z0-9_-]{11}$")

  fun isValid(url: String): Boolean {
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "http" && scheme != "https") return false
    if (uri.rawUserInfo != null) return false

    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
    val videoId = when (host) {
      "youtube.com", "m.youtube.com", "music.youtube.com" -> youtubeComVideoId(uri)
      "youtu.be" -> {
        val path = uri.path.trim('/')
        path.takeIf { it.isNotEmpty() && '/' !in it }
      }
      else -> null
    } ?: return false

    return videoIdPattern.matches(videoId)
  }

  private fun youtubeComVideoId(uri: URI): String? {
    val path = uri.path.trimEnd('/')
    if (path == "/watch") {
      val query = uri.rawQuery ?: return null
      return query.split('&').firstNotNullOfOrNull { parameter ->
        val keyValue = parameter.split('=', limit = 2)
        if (keyValue.size == 2 && URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8) == "v") {
          URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8)
        } else {
          null
        }
      }
    }

    val segments = path.split('/').filter(String::isNotEmpty)
    if (segments.size == 2 && segments[0] in setOf("shorts", "embed", "live")) {
      return segments[1]
    }
    return null
  }
}
