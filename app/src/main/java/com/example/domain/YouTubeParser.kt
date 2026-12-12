package com.example.domain

import android.net.Uri
import java.util.Locale
import kotlin.math.floor

object YouTubeParser {

    fun parseTimeSeconds(value: String): Double? {
        val raw = value.trim()
        if (raw.isEmpty()) return null
        val numberRegex = Regex("""^\d+(\.\d+)?$""")
        if (numberRegex.matches(raw)) {
            return raw.toDoubleOrNull()
        }
        val parts = raw.split(":")
        if (parts.size > 3 || parts.any { it.trim().isEmpty() || !numberRegex.matches(it.trim()) }) {
            return null
        }
        var total = 0.0
        for (part in parts) {
            val num = part.trim().toDoubleOrNull() ?: return null
            total = total * 60.0 + num
        }
        return total
    }

    fun formatClock(seconds: Double?): String {
        if (seconds == null || !seconds.isFinite() || seconds < 0) return "—"
        val total = floor(seconds).toLong()
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatEditorSeconds(seconds: Float): String {
        val clamped = seconds.coerceAtLeast(0f)
        val mins = (clamped / 60f).toInt()
        val secs = clamped % 60f
        return String.format(Locale.US, "%d:%04.1f", mins, secs)
    }

    fun formatSecondsLabel(seconds: Double?): String {
        if (seconds == null || !seconds.isFinite()) return "Invalid"
        return if (seconds == floor(seconds)) {
            "${seconds.toLong()} sec"
        } else {
            String.format(Locale.US, "%.1f sec", seconds)
        }
    }

    fun extractYouTubeId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val uri = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            return null
        }
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.US) ?: return null

        if (host == "youtu.be" || host.endsWith(".youtu.be")) {
            val segments = uri.pathSegments.filter { it.isNotBlank() }
            return segments.firstOrNull()?.takeIf { isValidVideoId(it) }
        }

        if (host != "youtube.com" && !host.endsWith(".youtube.com")) return null

        val path = uri.path.orEmpty()
        if (path == "/watch") {
            return uri.getQueryParameter("v")?.takeIf { isValidVideoId(it) }
        }

        val match = Regex("""^/(embed|shorts|live)/([^/?]+)""").find(path)
        return match?.groupValues?.getOrNull(2)?.takeIf { isValidVideoId(it) }
    }

    fun isYouTubeHost(url: String): Boolean {
        val uri = try {
            Uri.parse(url.trim())
        } catch (_: Exception) {
            return false
        }
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtu.be" || host.endsWith(".youtu.be")
    }

    fun buildTimestampUrl(videoId: String, startSeconds: Double): String {
        val t = floor(startSeconds).toLong().coerceAtLeast(0L)
        return Uri.Builder()
            .scheme("https")
            .authority("www.youtube.com")
            .path("/watch")
            .appendQueryParameter("v", videoId)
            .appendQueryParameter("t", "${t}s")
            .build()
            .toString()
    }

    fun buildEmbedUrl(videoId: String, startSeconds: Double, endSeconds: Double): String {
        val start = floor(startSeconds).toLong().coerceAtLeast(0L)
        val end = floor(endSeconds).toLong().coerceAtLeast(start + 1L)
        return Uri.Builder()
            .scheme("https")
            .authority("www.youtube-nocookie.com")
            .path("/embed/$videoId")
            .appendQueryParameter("start", start.toString())
            .appendQueryParameter("end", end.toString())
            .appendQueryParameter("playsinline", "1")
            .appendQueryParameter("rel", "0")
            .build()
            .toString()
    }

    private fun isValidVideoId(id: String): Boolean {
        return id.isNotBlank() && id.length <= 32 && !id.contains("/")
    }
}
