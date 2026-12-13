package com.maglev.engine

import java.io.File

/**
 * Converts native link-download snapshots into explicit UI states.
 * State is a Rust externally-tagged enum; byte counts use DlRecord.held.
 */
internal object MaglevDownloadStateMapper {
    fun map(
        item: Map<String, Any?>,
        downloadId: String,
        defaultFolder: File,
        fallbackName: String,
    ): MaglevDownloadState {
        val rawState = item["state"]
        val taggedState = rawState as? Map<*, *>
        val state = when {
            rawState is String -> rawState
            taggedState?.isNotEmpty() == true -> taggedState.keys.firstOrNull()?.toString()
            else -> null
        } ?: return MaglevDownloadState.Failed(
            "INVALID_STATE",
            "Maglev returned a download with an unreadable state: ${rawState?.toString() ?: "missing"}.",
        )
        val stateDetail = taggedState?.get(state)?.toString()

        fun longValue(key: String): Long =
            (item[key] as? Number)?.toLong() ?: item[key]?.toString()?.toLongOrNull() ?: 0L

        // Native DlRecord serializes bytes on disk as "held", not "downloaded".
        val downloaded = (if (item.containsKey("held")) longValue("held") else longValue("downloaded")).coerceAtLeast(0L)
        val size = longValue("size").coerceAtLeast(0L)
        val progress = if (size > 0L) {
            (downloaded.toDouble() / size.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        return when (state.lowercase()) {
            "none", "resolving" -> MaglevDownloadState.Preparing
            "queued" -> MaglevDownloadState.Waiting(downloadId, progress)
            "paused" -> {
                val reason = item["paused_tag"] as? String
                    ?: item["paused_by"] as? String
                    ?: item["pause_reason"] as? String
                    ?: stateDetail
                    ?: "unknown"
                MaglevDownloadState.Paused(downloadId, reason.lowercase(), progress)
            }
            "downloading" -> MaglevDownloadState.Downloading(
                downloadId = downloadId,
                downloadedBytes = downloaded,
                totalBytes = size,
                speedBps = longValue("down_bps").coerceAtLeast(0L),
                progress = progress,
            )
            "verifying" -> MaglevDownloadState.Muxing(downloadId)
            "finished" -> {
                val folder = (item["folder"] as? String)?.takeIf { it.isNotBlank() }?.let(::File)
                    ?: defaultFolder
                val name = (item["name"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackName
                val file = File(folder, name)
                if (!file.isFile || file.length() <= 0L) {
                    MaglevDownloadState.Failed("MISSING_OUTPUT", "Maglev finished, but the output file is missing or empty.")
                } else {
                    MaglevDownloadState.Completed(downloadId, file, name)
                }
            }
            "needslink" -> MaglevDownloadState.Failed(
                "NEEDS_LINK",
                "The source requires a refreshed video link. Paste the video URL again and retry.",
            )
            "error" -> {
                val error = item["error"] as? Map<*, *>
                val message = (error?.get("message") as? String)?.takeIf { it.isNotBlank() }
                    ?: (item["error"] as? String)?.takeIf { it.isNotBlank() }
                    ?: (item["notice"] as? String)?.takeIf { it.isNotBlank() }
                    ?: "Maglev reported a download error: ${stateDetail ?: "unknown error"}."
                val code = (error?.get("code") as? String)?.takeIf { it.isNotBlank() }
                    ?: stateDetail?.replace(Regex("([a-z])([A-Z])"), "\\$1_\\$2")?.uppercase()
                    ?: "DOWNLOAD_ERROR"
                MaglevDownloadState.Failed(code, message)
            }
            "gone" -> MaglevDownloadState.Failed("GONE", "The download was removed from Maglev.")
            else -> MaglevDownloadState.Failed("UNKNOWN_STATE", "Maglev returned an unrecognized download state: $state.")
        }
    }
}
