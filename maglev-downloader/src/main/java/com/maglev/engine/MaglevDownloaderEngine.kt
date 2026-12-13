package com.maglev.engine

import android.content.Context
import android.util.Log
import com.maglev.engine.storage.StreamMuxer
import com.maglev.engine.util.Json
import com.maglev.engine.videosites.MaglevVideoException
import com.maglev.engine.videosites.MaglevVideoExtractor
import com.maglev.engine.videosites.VideoSiteInfo
import com.maglev.engine.videosites.VideoStreams
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

/**
 * Clean Kotlin facade over Maglev's Rust JNI core (`libmaglev_core.so`), `youtubedl-android`
 * extractor, and Media3 [StreamMuxer] joiner.
 *
 * Copyright (C) Kaos599 / Maglev contributors — GPL-3.0-or-later.
 */
data class MaglevEngineStatus(
    val nativeCoreLoaded: Boolean,
    val nativeVersion: String?,
    val loadError: String?,
)

data class MaglevDownloadOption(
    val id: String,
    val label: String,
    val detail: String,
    val height: Int?,
    val ext: String,
    val audioOnly: Boolean,
    val requiresMux: Boolean,
    val estBytes: Long?,
    internal val rawOption: VideoSiteInfo.Option,
)

data class MaglevMediaInfo(
    val title: String,
    val videoId: String,
    val site: String,
    val thumbnailUrl: String?,
    val durationSec: Double?,
    val soundName: String?,
    val options: List<MaglevDownloadOption>,
    internal val rawInfo: VideoSiteInfo.Info,
)

sealed interface MaglevDownloadState {
    data object Preparing : MaglevDownloadState
    data class Downloading(
        val downloadId: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBps: Long,
        val progress: Float,
    ) : MaglevDownloadState

    data class Waiting(val downloadId: String, val progress: Float) : MaglevDownloadState
    data class Paused(val downloadId: String, val reason: String, val progress: Float) : MaglevDownloadState
    data class Muxing(val downloadId: String) : MaglevDownloadState
    data class Completed(val downloadId: String, val file: File, val fileName: String) : MaglevDownloadState
    data class Failed(val code: String, val message: String) : MaglevDownloadState
    data object Cancelled : MaglevDownloadState
}

object MaglevDownloaderEngine {
    private const val TAG = "MaglevDownloaderEngine"
    private const val POLL_INTERVAL_MS = 250L
    private const val FORMAT_LOOKUP_TIMEOUT_MS = 120_000L
    private const val DEFAULT_SEGMENTS = 8
    private const val DEFAULT_STREAM_CHUNKS = 6
    private const val REASON_STARTUP = "startup"

    private val lifecycleLock = Any()
    private val muxTracker = MuxTracker()
    private val muxScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var nativeInitialized = false

    @Volatile
    private var workSwept = false

    fun engineStatus(): MaglevEngineStatus {
        val loaded = NativeCore.loaded
        val version = if (loaded) {
            runCatching {
                val parsed = Json.parseObject(NativeCore.nativeVersion())
                (parsed["version"] as? String) ?: parsed["value"]?.toString() ?: "loaded"
            }.getOrNull()
        } else {
            null
        }
        return MaglevEngineStatus(
            nativeCoreLoaded = loaded,
            nativeVersion = version,
            loadError = NativeCore.loadError,
        )
    }

    suspend fun fetchFormats(context: Context, url: String): Result<MaglevMediaInfo> =
        withContext(Dispatchers.IO) {
            try {
                val info = withTimeout(FORMAT_LOOKUP_TIMEOUT_MS) {
                    MaglevVideoExtractor.resolve(context.applicationContext, url)
                }
                val mappedOptions = info.options.map { opt ->
                    val kindTag = when {
                        opt.audioOnly -> "Audio (${opt.ext})"
                        opt.audio != null -> "${opt.ext.uppercase()} · video + audio mux"
                        opt.stream != null -> "${opt.ext.uppercase()} · ${opt.stream.uppercase()} stream"
                        else -> opt.ext.uppercase()
                    }
                    MaglevDownloadOption(
                        id = opt.id,
                        label = VideoSiteInfo.line(opt),
                        detail = kindTag,
                        height = opt.height,
                        ext = opt.ext,
                        audioOnly = opt.audioOnly,
                        requiresMux = opt.audio != null || opt.stream != null || opt.extractAudio,
                        estBytes = opt.estBytes,
                        rawOption = opt,
                    )
                }
                Result.success(
                    MaglevMediaInfo(
                        title = info.title,
                        videoId = info.id,
                        site = info.site,
                        thumbnailUrl = info.thumbnail,
                        durationSec = info.durationSec,
                        soundName = info.soundName,
                        options = mappedOptions,
                        rawInfo = info,
                    ),
                )
            } catch (e: MaglevVideoException) {
                Result.failure(e)
            } catch (_: TimeoutCancellationException) {
                Result.failure(MaglevVideoException("LOOKUP_TIMEOUT", "Format lookup took too long. Check the connection and try again."))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                Result.failure(MaglevVideoException("FAILED", t.message ?: "Failed to read video metadata."))
            }
        }

    fun download(
        context: Context,
        info: MaglevMediaInfo,
        option: MaglevDownloadOption,
        pageUrl: String,
    ): Flow<MaglevDownloadState> = flow {
        val appCtx = context.applicationContext
        var activeDownloadId: String? = null
        try {
            emit(MaglevDownloadState.Preparing)

            val initErr = ensureNativeInitialized(appCtx)
            if (initErr != null) {
                emit(initErr)
                return@flow
            }

            val downloadDir = downloadsDir(appCtx)
            if (!downloadDir.exists() && !downloadDir.mkdirs()) {
                emit(MaglevDownloadState.Failed("STORAGE_UNAVAILABLE", "KLYRO could not create its download folder. Check device storage and free space."))
                return@flow
            }
            sweepWorkOnce(appCtx, downloadDir)

            val addResult = addVideoDownload(
                info = info.rawInfo,
                option = option.rawOption,
                pageUrl = pageUrl,
                folder = downloadDir.absolutePath,
            )
            if (addResult["ok"] != true) {
                val code = addResult["code"] as? String ?: "ADD_FAILED"
                val msg = addResult["message"] as? String ?: "Could not start Maglev download."
                emit(MaglevDownloadState.Failed(code, msg))
                return@flow
            }

            val downloadId = (addResult["id"] as? String)
                ?: (addResult["value"] as? Map<*, *>)?.get("id") as? String
            if (downloadId.isNullOrBlank()) {
                emit(MaglevDownloadState.Failed("INTERNAL", "Maglev engine did not return a download id."))
                return@flow
            }
            activeDownloadId = downloadId

            while (currentCoroutineContext().isActive) {
                val listRes = Json.parseObject(NativeCore.nativeListTorrents())
                if (listRes["ok"] == false) {
                    val message = listRes["message"] as? String ?: "Maglev could not read its download queue."
                    emit(MaglevDownloadState.Failed("QUEUE_READ_FAILED", message))
                    return@flow
                }
                val downloads = Json.list(listRes["downloads"])
                drivePendingMuxes(appCtx, downloads)

                val item = downloads.firstOrNull { it["id"] == downloadId }
                if (item == null) {
                    emit(MaglevDownloadState.Failed("GONE", "Download disappeared from Maglev session."))
                    return@flow
                }

                val mapped = MaglevDownloadStateMapper.map(
                    item = item,
                    downloadId = downloadId,
                    defaultFolder = downloadDir,
                    fallbackName = VideoSiteInfo.fileName(info.rawInfo, option.rawOption),
                )
                emit(mapped)
                when (mapped) {
                    is MaglevDownloadState.Completed,
                    is MaglevDownloadState.Failed,
                    is MaglevDownloadState.Paused -> return@flow
                    else -> Unit
                }
                delay(POLL_INTERVAL_MS)
            }
            emit(MaglevDownloadState.Cancelled)
        } catch (cancelled: CancellationException) {
            activeDownloadId?.let { id -> runCatching { NativeCore.nativeCancelDownload(id) } }
            throw cancelled
        } catch (failure: Throwable) {
            Log.e(TAG, "Maglev download pipeline failed", failure)
            emit(
                MaglevDownloadState.Failed(
                    code = "ENGINE_EXCEPTION",
                    message = failure.message?.takeIf { it.isNotBlank() }
                        ?: "Maglev stopped unexpectedly. Check your connection and device storage, then retry.",
                ),
            )
        }
    }.flowOn(Dispatchers.IO)

    fun cancelDownload(downloadId: String) {
        if (!NativeCore.loaded) return
        runCatching { NativeCore.nativeCancelDownload(downloadId) }
    }

    private fun downloadsDir(context: Context): File = File(context.filesDir, "maglev_downloads")
    private fun sessionDir(context: Context): File = File(context.filesDir, "maglev_session")

    private fun ensureNativeInitialized(context: Context): MaglevDownloadState.Failed? {
        if (!NativeCore.loaded) {
            val detail = NativeCore.loadError?.let { " ($it)" } ?: ""
            return MaglevDownloadState.Failed(
                code = "ENGINE_UNAVAILABLE",
                message = "Maglev native Rust core (libmaglev_core.so) is not packaged in this APK$detail. Build the APK via GitHub Actions (.github/workflows/build-apk.yml) to compile Maglev's Rust engine.",
            )
        }
        if (nativeInitialized) return null
        synchronized(lifecycleLock) {
            if (nativeInitialized) return null
            val sessionDir = sessionDir(context)
            if (!sessionDir.exists() && !sessionDir.mkdirs()) {
                return MaglevDownloadState.Failed("SESSION_STORAGE_UNAVAILABLE", "KLYRO could not create Maglev's session folder.")
            }
            val downloadDir = downloadsDir(context)
            if (!downloadDir.exists() && !downloadDir.mkdirs()) {
                return MaglevDownloadState.Failed("DOWNLOAD_STORAGE_UNAVAILABLE", "KLYRO could not create Maglev's download folder.")
            }

            // This setting is process-wide and must be applied before nativeInit.
            val networkRes = Json.parseObject(NativeCore.nativeSetNetworkOff(false))
            if (networkRes["ok"] != true) {
                return MaglevDownloadState.Failed(
                    networkRes["code"] as? String ?: "NETWORK_INIT_FAILED",
                    networkRes["message"] as? String ?: "Maglev could not initialize network access.",
                )
            }

            val res = Json.parseObject(NativeCore.nativeInit("", sessionDir.absolutePath, downloadDir.absolutePath))
            if (res["ok"] != true) {
                val code = res["code"] as? String ?: "INIT_FAILED"
                val msg = res["message"] as? String ?: "Failed to initialize Maglev core."
                return MaglevDownloadState.Failed(code, msg)
            }

            // Clear the Rust startup governance hold so link/stream downloads run immediately.
            val transferRes = Json.parseObject(NativeCore.nativeSetTransfersAllowed(true, REASON_STARTUP))
            if (transferRes["ok"] != true) {
                return MaglevDownloadState.Failed(
                    transferRes["code"] as? String ?: "STARTUP_HOLD_FAILED",
                    transferRes["message"] as? String ?: "Maglev could not release its startup transfer hold.",
                )
            }
            nativeInitialized = true
            return null
        }
    }

    private fun sweepWorkOnce(context: Context, downloadDir: File) {
        if (workSwept) return
        workSwept = true
        runCatching { StreamMuxer.sweepWork(context) + StreamMuxer.sweepTemp(listOf(downloadDir)) }
    }

    private fun addVideoDownload(
        info: VideoSiteInfo.Info,
        option: VideoSiteInfo.Option,
        pageUrl: String,
        folder: String,
    ): Map<String, Any?> {
        val baseCamel = LinkedHashMap(VideoSiteInfo.addOptions(info, option, pageUrl, folder))
        val baseSnake = LinkedHashMap<String, Any?>()
        @Suppress("UNCHECKED_CAST")
        baseSnake.putAll(Json.snakeify(baseCamel) as Map<String, Any?>)
        baseSnake["sort"] = false

        if (option.stream != null) {
            val probeOpts = mapOf("headers" to baseSnake["headers"])
            val probe = Json.parseObject(
                NativeCore.nativeProbeStream(option.video.url, Json.toJson(probeOpts), VideoStreams.PROBE_MS),
            )
            if (probe["ok"] != true) return probe
            val streamSel = VideoStreams.selection(probe, option.height, option.audioOnly)
                ?: return Json.failure("SITE_NO_FORMAT", "Maglev cannot save this stream variant.")
            @Suppress("UNCHECKED_CAST")
            baseSnake["stream"] = Json.snakeify(streamSel) as Map<String, Any?>
            baseSnake["stream_chunks"] = DEFAULT_STREAM_CHUNKS
            if (option.audioOnly) baseSnake["extract_audio"] = true
            return attachDuplicateDownload(
                Json.parseObject(NativeCore.nativeAddDownload(option.video.url, Json.toJson(baseSnake))),
            )
        }

        if (option.audio != null) {
            baseSnake["stream_chunks"] = DEFAULT_STREAM_CHUNKS
        } else {
            baseSnake["segments"] = DEFAULT_SEGMENTS
        }
        return attachDuplicateDownload(
            Json.parseObject(NativeCore.nativeAddDownload(option.video.url, Json.toJson(baseSnake))),
        )
    }

    /**
     * Reattach to a queue item when Maglev reports DUPLICATE. Retrying a paused or failed item
     * must not create a second record or turn a valid existing download into a dead-end error.
     */
    private fun attachDuplicateDownload(addResult: Map<String, Any?>): Map<String, Any?> {
        if (addResult["ok"] == true || addResult["code"] != "DUPLICATE") return addResult
        val id = addResult["id"] as? String
            ?: return Json.failure("DUPLICATE_NOT_FOUND", "Maglev reported a duplicate without its download id.")

        val listResult = Json.parseObject(NativeCore.nativeListTorrents())
        if (listResult["ok"] != true) {
            return Json.failure(
                "DUPLICATE_LOOKUP_FAILED",
                listResult["message"] as? String ?: "KLYRO couldn't reconnect to the existing download.",
            )
        }
        val existing = Json.list(listResult["downloads"]).firstOrNull { it["id"] == id }
            ?: return Json.failure("DUPLICATE_NOT_FOUND", "The existing Maglev download is no longer in its queue.")

        when (existing["state"] as? String) {
            "error" -> {
                val retry = Json.parseObject(NativeCore.nativeRetryDownload(id))
                if (retry["ok"] != true) return retry
            }
            "paused" -> {
                if (existing["paused_by"] == "user") {
                    val resume = Json.parseObject(NativeCore.nativeResumeDownload(id))
                    if (resume["ok"] != true) return resume
                }
            }
            "needs_link" -> return Json.failure(
                "NEEDS_LINK",
                "The existing download needs a refreshed source link. Check the video URL again and retry.",
            )
        }
        return mapOf("ok" to true, "id" to id)
    }

    private fun drivePendingMuxes(context: Context, downloads: List<Map<String, Any?>>) {
        for (job in muxTracker.claim(downloads)) {
            muxScope.launch {
                val outcome = MuxRunner.run(
                    job = job,
                    mux = { v, a, o ->
                        val r = StreamMuxer.mux(context, job.id, v, a, o)
                        Log.i(TAG, "mux ${job.id}: ${r.bytes} bytes via ${r.route}")
                    },
                    finish = { id, ok, message ->
                        val res = Json.parseObject(NativeCore.nativeFinishMux(id, ok, message))
                        res["ok"] == true
                    },
                    remux = { src, o ->
                        val r = StreamMuxer.remux(context, job.id, src, o)
                        Log.i(TAG, "remux ${job.id}: ${r.bytes} bytes via ${r.route}")
                    },
                    extract = { src, o ->
                        val r = StreamMuxer.extractAudio(context, job.id, src, o)
                        Log.i(TAG, "extract ${job.id}: ${r.bytes} bytes via ${r.route}")
                    },
                )
                if (outcome == MuxOutcome.NOT_REPORTED) {
                    muxTracker.release(job.id)
                }
            }
        }
    }
}
