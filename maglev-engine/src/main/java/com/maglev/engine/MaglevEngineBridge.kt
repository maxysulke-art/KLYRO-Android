package com.maglev.engine

import android.content.Context
import android.net.Uri
import com.maglev.engine.storage.StorageManager
import com.maglev.engine.videosites.VideoJobs
import com.maglev.engine.videosites.VideoWork
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** KLYRO adapter. Maglev retains all extraction, quality selection and download logic. */
object MaglevEngineBridge {
    @Volatile private var appContext: Context? = null

    data class StartResult(val jobId: String?, val error: String? = null)
    data class DownloadStatus(
        val state: String,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long?,
        val speedBytesPerSecond: Long,
        val etaSeconds: Long,
        val fileName: String?,
        val message: String,
        val finished: Boolean = false,
        val failed: Boolean = false,
    )
    data class CompletedFile(val name: String, val uri: String)

    fun attach(context: Context) {
        val app = context.applicationContext
        appContext = app
        EngineHost.attach(app)
    }

    suspend fun start(url: String, quality: String): StartResult = withContext(Dispatchers.IO) {
        val context = appContext ?: return@withContext StartResult(null, "Maglev is not attached to the app.")
        try {
            when (val result = VideoJobs.createDirect(context, url, null, quality)) {
                is VideoJobs.Direct.Added -> StartResult(result.id)
                VideoJobs.Direct.Already -> StartResult(findJob(context, url)?.get("id") as? String)
                VideoJobs.Direct.Failed -> StartResult(null, "Maglev couldn't save the download job.")
            }
        } catch (t: Throwable) {
            StartResult(null, t.message ?: "Maglev couldn't start this download.")
        }
    }

    suspend fun poll(url: String, jobId: String?): DownloadStatus = withContext(Dispatchers.IO) {
        val context = appContext ?: return@withContext pending("Maglev is not attached to the app.")
        try {
            val job = findJob(context, url, jobId)
            if (job != null) {
                val state = job["state"] as? String ?: "waiting"
                if (state == "failed") {
                    return@withContext DownloadStatus(
                        state, 0f, 0L, null, 0L, -1L, job["title"] as? String,
                        (job["message"] as? String)?.takeIf { it.isNotBlank() }
                            ?: "Maglev couldn't download this video.",
                        failed = true,
                    )
                }
                val message = when (state) {
                    "waiting" -> "Waiting for Maglev to start the video read…"
                    "reading" -> "Reading video information…"
                    "adding" -> "Preparing the selected video quality…"
                    else -> "Maglev is preparing your download…"
                }
                return@withContext pending(message, state)
            }

            val download = findDownload(context, url)
                ?: return@withContext pending("Connecting to the Maglev download engine…")
            val state = download["state"] as? String ?: "resolving"
            val downloaded = (download["downloaded"] as? Number)?.toLong() ?: 0L
            val total = (download["size"] as? Number)?.toLong()?.takeIf { it > 0L }
            val speed = (download["down_bps"] as? Number)?.toLong() ?: 0L
            val eta = (download["eta"] as? Number)?.toLong() ?: -1L
            val name = download["name"] as? String
            val error = (download["error"] as? Map<*, *>)?.get("message") as? String
            val finished = state == "finished"
            val failed = state == "error" || state == "needs_link"
            val message = when (state) {
                "resolving" -> "Resolving the video source…"
                "queued" -> "Waiting for a download slot…"
                "downloading" -> "Downloading ${name ?: "video"}"
                "paused" -> "Download paused by Maglev."
                "verifying" -> "Finalizing the downloaded video…"
                "finished" -> "Download saved to your device."
                "needs_link" -> error ?: "The source link needs to be refreshed."
                "error" -> error ?: "Maglev couldn't finish this download."
                else -> "Maglev: $state"
            }
            DownloadStatus(
                state,
                if (finished) 1f else if (total != null) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f,
                downloaded, total, speed, eta, name, message, finished, failed,
            )
        } catch (t: Throwable) {
            pending(t.message ?: "Couldn't read Maglev download status.")
        }
    }

    suspend fun cancel(url: String, jobId: String?) = withContext(Dispatchers.IO) {
        val context = appContext ?: return@withContext
        val job = findJob(context, url, jobId)
        val id = jobId ?: (job?.get("id") as? String)
        if (id != null) {
            try { VideoJobs.cancel(context, id) } catch (_: Throwable) { }
        }
        val downloadId = findDownload(context, url)?.get("id") as? String
        if (downloadId != null) {
            try { EngineHost.removeDownload(downloadId, true) } catch (_: Throwable) { }
        }
    }

    suspend fun completedFile(url: String): CompletedFile? = withContext(Dispatchers.IO) {
        val context = appContext ?: return@withContext null
        val download = findDownload(context, url) ?: return@withContext null
        if (download["state"] != "finished") return@withContext null
        val id = download["id"] as? String ?: return@withContext null
        val name = download["name"] as? String ?: return@withContext null
        val copiedUri = StorageManager.copiedUri(context, "dl:$id")
        val folder = download["folder"] as? String
        val uri = copiedUri ?: folder?.let { Uri.fromFile(File(it, name)).toString() }
        uri?.let { CompletedFile(name, it) }
    }

    private fun findJob(context: Context, url: String, jobId: String? = null): Map<String, Any?>? {
        val jobs = VideoWork.list(context)["jobs"] as? List<*> ?: return null
        return jobs.asSequence()
            .mapNotNull { it as? Map<String, Any?> }
            .firstOrNull {
                (jobId != null && it["id"] == jobId) ||
                    VideoWork.pageLinkMatches(it["url"] as? String, url)
            }
    }

    private fun findDownload(context: Context, url: String): Map<String, Any?>? {
        val result = EngineHost.listTorrents()
        if (result["ok"] != true) return null
        val downloads = result["downloads"] as? List<*> ?: return null
        return downloads.asSequence()
            .mapNotNull { it as? Map<String, Any?> }
            .firstOrNull { VideoWork.pageLinkMatches(it["page_url"] as? String, url) }
    }

    private fun pending(message: String, state: String = "waiting") = DownloadStatus(
        state, 0f, 0L, null, 0L, -1L, null, message,
    )
}
