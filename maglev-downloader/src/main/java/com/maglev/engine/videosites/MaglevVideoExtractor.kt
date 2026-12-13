package com.maglev.engine.videosites

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Extracts video formats and media metadata via Maglev's pinned `youtubedl-android` integration
 * (`--dump-single-json --no-playlist`) and parses them using [VideoSiteInfo].
 *
 * Copyright (C) Kaos599 / Maglev contributors — GPL-3.0-or-later.
 */
internal class MaglevVideoException(val code: String, override val message: String) : Exception(message)

internal object MaglevVideoExtractor {
    @Volatile
    private var initialized = false
    private val processSeq = AtomicLong(0L)
    private val workers = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "maglev-format-lookup").apply { isDaemon = true }
    }

    private val TOP_KEYS = listOf(
        "id", "title", "uploader", "thumbnail", "duration", "extractor_key",
        "webpage_url", "is_live", "live_status", "_type", "playlist_count",
    )

    private val FORMAT_KEYS = listOf(
        "format_id", "url", "ext", "vcodec", "acodec", "height", "width",
        "filesize", "filesize_approx", "tbr", "abr", "audio_channels",
        "protocol", "http_headers", "language", "language_preference",
        "format_note", "has_drm", "dynamic_range", "manifest_url",
    )

    private val DRM_HINTS = listOf("drm protected", "widevine", "is drm", "drm-protected")
    private val UNAVAILABLE_HINTS = listOf(
        "video unavailable", "has been removed", "private video", "not available in your country",
        "video is private", "this video is unavailable", "no longer available", "been terminated",
        "geo restrict", "video is not available", "is not available in your", "this video is not available",
    )
    private val UPCOMING_HINTS = listOf("premieres in", "this live event will begin", "is upcoming")
    private val LOGIN_HINTS = listOf(
        "login", "log in", "sign in", "members-only", "join this channel",
        "confirm your age", "age-restricted",
    )
    private val NO_VIDEO_HINTS = listOf(
        "no video could be found", "no video in this", "no video formats found",
        "no media found", "there is no video", "is not a video",
    )

    fun ensureInit(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                val appCtx = context.applicationContext
                YtDlpInstall.recover(appCtx)
                YoutubeDL.init(appCtx)
            } catch (t: Throwable) {
                throw MaglevVideoException(
                    "YTDLP_UNAVAILABLE",
                    "yt-dlp could not initialize: ${t.message ?: t.javaClass.simpleName}",
                )
            }
            initialized = true
        }
    }

    fun nextProcessId(): String = "maglev-clip-${processSeq.incrementAndGet()}"

    fun cancel(processId: String) {
        runCatching { YoutubeDL.destroyProcessById(processId) }
    }

    suspend fun resolve(context: Context, url: String): VideoSiteInfo.Info =
        suspendCancellableCoroutine { continuation ->
            val processId = nextProcessId()
            val task: Future<*> = workers.submit {
                try {
                    val result = resolveBlocking(context, url, processId)
                    if (continuation.isActive) continuation.resume(result)
                } catch (failure: Throwable) {
                    if (continuation.isActive) continuation.resumeWithException(failure)
                }
            }
            continuation.invokeOnCancellation {
                cancel(processId)
                task.cancel(true)
            }
        }

    private fun resolveBlocking(context: Context, url: String, processId: String): VideoSiteInfo.Info {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            throw MaglevVideoException("INVALID_URL", "Enter a valid http(s) video URL.")
        }
        ensureInit(context)

        val request = YoutubeDLRequest(cleanUrl).apply {
            addOption("--dump-single-json")
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--socket-timeout", 20)
        }

        val response = try {
            YtDlpInstall.reading {
                YoutubeDL.execute(request, processId, null)
            }
        } catch (_: YoutubeDL.CanceledException) {
            throw MaglevVideoException("CANCELLED", "Format lookup was cancelled.")
        } catch (t: Throwable) {
            throw classifyError(t.message)
        }

        val raw = try {
            JSONObject(response.out.trim())
        } catch (_: Throwable) {
            throw MaglevVideoException("PARSE_ERROR", "Could not read format metadata from yt-dlp.")
        }

        val trimmed = trim(raw)
        checkReadable(trimmed)?.let { throw it }

        val phoneLang = context.resources.configuration.locales.takeIf { !it.isEmpty }?.get(0)?.language
        val info = VideoSiteInfo.build(trimmed, phoneLanguage = phoneLang)
        if (info.options.isEmpty()) {
            throw MaglevVideoException("SITE_NO_FORMAT", "No compatible MP4/audio formats found for this URL.")
        }
        return info
    }

    internal fun trim(raw: JSONObject): JSONObject {
        val entries = raw.optJSONArray("entries")
        val picked = if (!raw.has("formats") && entries != null) {
            var found: JSONObject? = null
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val fmts = entry.optJSONArray("formats")
                if (fmts != null && fmts.length() > 0) {
                    found = entry
                    break
                }
            }
            found ?: entries.optJSONObject(0)
        } else {
            null
        }
        val src = picked ?: raw
        val out = JSONObject()
        for (k in TOP_KEYS) {
            if (src.has(k) && !src.isNull(k)) out.put(k, src.get(k))
        }
        val formats = JSONArray()
        val list = src.optJSONArray("formats")
        if (list != null) {
            for (i in 0 until list.length()) {
                val f = list.optJSONObject(i) ?: continue
                val keep = JSONObject()
                for (k in FORMAT_KEYS) {
                    if (f.has(k) && !f.isNull(k)) keep.put(k, f.get(k))
                }
                dropSecretHeaders(keep.optJSONObject("http_headers"))
                formats.put(keep)
            }
        }
        out.put("formats", formats)
        return out
    }

    private fun dropSecretHeaders(headers: JSONObject?) {
        if (headers == null) return
        for (k in headers.keys().asSequence().toList()) {
            if (k.equals("Cookie", ignoreCase = true) || k.equals("Authorization", ignoreCase = true)) {
                headers.remove(k)
            }
        }
    }

    internal fun checkReadable(trimmed: JSONObject): MaglevVideoException? {
        val liveStatus = trimmed.optString("live_status", "")
        if (liveStatus == "is_upcoming") {
            return MaglevVideoException("UPCOMING", "This premiere/upcoming stream has not started yet.")
        }
        if (trimmed.optBoolean("is_live", false) || liveStatus == "is_live") {
            return MaglevVideoException("LIVE", "Live streams cannot be downloaded while live.")
        }
        val formats = trimmed.optJSONArray("formats") ?: return null
        if (formats.length() == 0) return null

        var plain = 0
        var locked = 0
        var savable = 0
        var pieces = 0
        for (i in 0 until formats.length()) {
            val f = formats.optJSONObject(i) ?: continue
            if (f.optBoolean("has_drm", false)) {
                locked++
                continue
            }
            val p = f.optString("protocol", "")
            if (p == "https" || p == "http") {
                plain++
            } else if (p.startsWith("m3u8") || p == "http_dash_segments") {
                pieces++
                if (VideoSiteInfo.streamSavable(f)) savable++
            }
        }
        if (locked == formats.length()) {
            return MaglevVideoException("SITE_PROTECTED", "This video is DRM-protected and cannot be downloaded.")
        }
        if (plain == 0 && pieces > 0 && savable == 0) {
            return MaglevVideoException("STREAM_ONLY", "No downloadable progressive or supported HLS/DASH stream was found.")
        }
        return null
    }

    internal fun classifyError(message: String?): MaglevVideoException {
        val raw = message ?: ""
        val errorLines = raw.lines().map { it.trimStart() }.filter { it.startsWith("ERROR:") }
        val errors = if (errorLines.isEmpty()) listOf(raw) else errorLines
        val m = errors.joinToString("\n").lowercase()
        return when {
            m.contains("unsupported url") ->
                MaglevVideoException("NOT_SUPPORTED", "This URL is not supported by yt-dlp.")
            NO_VIDEO_HINTS.any { m.contains(it) } ->
                MaglevVideoException("NO_VIDEO", "No downloadable video formats were found at this link.")
            DRM_HINTS.any { m.contains(it) } ->
                MaglevVideoException("SITE_PROTECTED", "This video is DRM-protected.")
            m.contains("rate-limited by youtube") ->
                MaglevVideoException("RATE_LIMITED", "YouTube temporarily rate-limited this connection.")
            UNAVAILABLE_HINTS.any { m.contains(it) } ->
                MaglevVideoException("VIDEO_UNAVAILABLE", "Video is unavailable, private, or region-locked.")
            UPCOMING_HINTS.any { m.contains(it) } ->
                MaglevVideoException("UPCOMING", "This premiere has not started yet.")
            m.contains("--cookies") || LOGIN_HINTS.any { m.contains(it) } ->
                MaglevVideoException("NEEDS_LOGIN", "This video requires authentication or age confirmation on the source site.")
            else ->
                MaglevVideoException("FAILED", errors.lastOrNull()?.removePrefix("ERROR:")?.trim().orEmpty().ifEmpty { "Could not read video formats." })
        }
    }
}
