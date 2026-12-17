package com.example.data

/** Stable yt-dlp selection rules shared by the worker and unit tests. */
object YtDlpFormatSelector {
  val supportedQualities = listOf("360p", "480p", "720p", "1080p", "Best")

  fun formatSelector(quality: String): String {
    require(quality in supportedQualities) { "Unsupported quality: $quality" }
    // bv* supports video-only and already-muxed video formats; ba is preferred when
    // a separate audio stream exists. This avoids the deprecated bare "-f best".
    return "bv*+ba/b"
  }

  fun sortExpression(quality: String): String? {
    require(quality in supportedQualities) { "Unsupported quality: $quality" }
    if (quality == "Best") return null
    return "height~${quality.removeSuffix("p")}"
  }

  fun friendlyError(message: String): String {
    val value = message.lowercase()
    return when {
      "403" in value || "forbidden" in value ->
        "YouTube refused this download (HTTP 403). Try again later; the video may require additional access."
      "po token" in value || "potoken" in value ->
        "YouTube requires a verification token that this downloader could not obtain. Try again later."
      "requested format is not available" in value || "no video formats found" in value ->
        "The selected quality is unavailable for this video. Try Best or another resolution."
      "private video" in value || "members-only" in value ->
        "This video is private or restricted and cannot be downloaded."
      else -> message.ifBlank { "The download failed. Please check the URL and try again." }
    }
  }
}