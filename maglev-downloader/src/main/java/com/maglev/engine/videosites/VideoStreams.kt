package com.maglev.engine.videosites

/**
 * HLS / DASH variant selection matching Maglev's `VideoStreams.kt` / `utils/videoSiteStream.ts`.
 * Copyright (C) Kaos599 / Maglev contributors — GPL-3.0-or-later.
 */
internal object VideoStreams {
    const val PROBE_MS = 15_000L

    private val VIDEO_CODEC = Regex(
        "(^|,)\\s*(avc[1-4]|hvc1|hev1|vp0?[89]|av01|dv[ah][1e]|mp4v|theora)",
        RegexOption.IGNORE_CASE,
    )

    private fun d(v: Any?): Double = (v as? Number)?.toDouble() ?: 0.0

    private fun isAudioOnly(v: Map<String, Any?>): Boolean {
        val codecs = (v["codecs"] as? String)?.trim().orEmpty()
        return v["height"] == null && codecs.isNotEmpty() && !VIDEO_CODEC.containsMatchIn(codecs)
    }

    private fun tallest(list: List<Map<String, Any?>>): Map<String, Any?>? =
        list.maxWithOrNull(compareBy<Map<String, Any?>>({ d(it["height"]) }, { d(it["bandwidth"]) }))

    internal fun selection(probe: Map<String, Any?>, height: Int?, audioOnly: Boolean): Map<String, Any?>? {
        @Suppress("UNCHECKED_CAST")
        val variants = (probe["variants"] as? List<Map<String, Any?>>).orEmpty()
        if (variants.isEmpty()) return null
        val picked = (if (audioOnly) {
            val sounds = variants.filter { isAudioOnly(it) }
            (if (sounds.isNotEmpty()) sounds else variants).maxByOrNull { d(it["bandwidth"]) }
        } else {
            val sized = variants.filter { it["height"] != null }
            if (height == null || sized.isEmpty()) {
                tallest(variants)
            } else {
                val under = sized.filter { d(it["height"]) <= height }
                if (under.isNotEmpty()) tallest(under) else sized.minByOrNull { d(it["height"]) }
            }
        }) ?: return null
        val sel = linkedMapOf<String, Any?>(
            "kind" to probe["kind"],
            "variantId" to picked["id"],
        )
        if (picked["audio"] == "separate") {
            @Suppress("UNCHECKED_CAST")
            val tracks = (probe["audio_tracks"] as? List<Map<String, Any?>>)
                ?: (probe["audioTracks"] as? List<Map<String, Any?>>).orEmpty()
            sel["audioId"] = tracks.firstOrNull()?.get("id")
        }
        return sel
    }
}
