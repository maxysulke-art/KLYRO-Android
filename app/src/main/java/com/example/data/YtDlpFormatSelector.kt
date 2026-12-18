package com.example.data

/** Stable yt-dlp selection rules shared by the worker and unit tests. */
object YtDlpFormatSelector {
  val supportedQualities = listOf("360p", "480p", "720p", "1080p", "Best")

  fun formatSelector(quality: String): String {
    require(quality in supportedQualities) { "Unsupported quality: $quality" }
    // Cap the requested height while allowing muxed fallbacks when separate tracks are unavailable.
    if (quality == "Best") return "bv*+ba/b"
    val height = quality.removeSuffix("p").toInt()
    return "bv*[height<=${height}]+ba/b[height<=${height}]/best[height<=${height}]/best"
  }

  fun fallbackFormatSelector(quality: String): String {
    require(quality in supportedQualities) { "Unsupported quality: $quality" }
    if (quality == "Best") return "best"
    val height = quality.removeSuffix("p").toInt()
    return "best[height<=${height}]/best"
  }

  fun isForbiddenError(error: Throwable): Boolean =
    generateSequence(error) { it.cause }.any {
      it.message.orEmpty().let { message ->
        message.contains("403") || message.contains("Forbidden", ignoreCase = true)
      }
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
      "unsatisfiedlinkerror" in value || ("couldn't find" in value && ("library" in value || ".so" in value)) ->
        "A required native downloader library could not be loaded. Copy the error details and share them for diagnosis."
      "foregroundservicestartnotallowed" in value || "foreground service" in value ->
        "Android did not allow the background download service to start. Keep KLYRO open and try again."
      "securityexception" in value || "permission denial" in value ->
        "Android denied a required download or notification permission. Check app permissions and try again."
      "no space left" in value || "enospc" in value ->
        "Your device may be out of storage space. Free up space and try again."
      else -> message.ifBlank { "The download failed. Please check the URL and try again." }
    }
  }
}