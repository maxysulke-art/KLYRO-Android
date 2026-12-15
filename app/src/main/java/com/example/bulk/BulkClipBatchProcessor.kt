package com.example.bulk

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.downloader.YoutubeDlEngine
import com.example.media.Media3VideoEditorEngine
import com.example.media.VideoEditRequest
import com.example.model.DownloadFormat
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

data class BulkClipBatchStatus(
  val running: Boolean = false,
  val progress: Float = 0f,
  val currentClip: Int = 0,
  val totalClips: Int = 0,
  val message: String = "Ready",
  val outputUris: List<String> = emptyList(),
  val error: String? = null,
)

object BulkClipBatchState {
  private val mutable = MutableStateFlow(BulkClipBatchStatus())
  val state: StateFlow<BulkClipBatchStatus> = mutable.asStateFlow()
  internal fun update(block: (BulkClipBatchStatus) -> BulkClipBatchStatus) = mutable.update(block)
}

class BulkClipBatchProcessor(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun getForegroundInfo() = foregroundInfo("Preparing clips")

  override suspend fun doWork(): Result {
    val url = inputData.getString("source_url").orEmpty()
    val clips = runCatching { decode(inputData.getString("clips_json").orEmpty()) }
      .getOrElse { return Result.failure(workDataOf("error" to "Invalid clip list")) }
      .filter { it.selected }
    if (url.isBlank() || clips.isEmpty()) return Result.failure(workDataOf("error" to "A source URL and selected clips are required"))

    val processId = "bulk-$id"
    val editor = Media3VideoEditorEngine(applicationContext)
    BulkClipBatchState.update { BulkClipBatchStatus(running = true, totalClips = clips.size, message = "Downloading source video") }
    return try {
      setForeground(foregroundInfo("Downloading source video"))
      val format = DownloadFormat("bulk-best", "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best", "1080p FHD", "MP4", "Automatic", "Best available", false)
      val source = YoutubeDlEngine.download(applicationContext, url, format, "", "", processId) { percent, _, status ->
        val progress = (percent / 100f).coerceIn(0f, 1f) * .25f
        BulkClipBatchState.update { it.copy(progress = progress, message = status.ifBlank { "Downloading source video" }) }
      }
      val outputs = mutableListOf<String>()
      clips.forEachIndexed { index, clip ->
        if (isStopped) throw kotlinx.coroutines.CancellationException("Batch cancelled")
        require(clip.endMs > clip.startMs) { "Clip ${index + 1} has an invalid time range." }
        val name = "%02d_%s.mp4".format(index + 1, clip.title.replace(Regex("[^A-Za-z0-9_-]+"), "_").take(60).ifBlank { "Clip" })
        val base = .25f + index.toFloat() / clips.size * .75f
        BulkClipBatchState.update { it.copy(currentClip = index + 1, progress = base, message = "Rendering $name") }
        setForeground(foregroundInfo("Rendering clip ${index + 1} of ${clips.size}"))
        val result = editor.export(
          VideoEditRequest(
            sourceUri = source.uri,
            outputName = name,
            trimStartMs = clip.startMs,
            trimEndMs = clip.endMs,
            mute = clip.muteAudio,
            verticalNineSixteen = false,
            verticalCrop = false,
            outputFolderName = "KLYRO_Exports",
          ),
        ) { percent ->
          BulkClipBatchState.update { it.copy(progress = (base + percent.coerceIn(0, 100) / 100f / clips.size * .75f).coerceIn(0f, 1f)) }
        }
        outputs += result.uri.toString()
        BulkClipBatchState.update { it.copy(outputUris = outputs.toList(), progress = (index + 1f) / clips.size, message = "Saved $name") }
      }
      BulkClipBatchState.update { it.copy(running = false, progress = 1f, currentClip = clips.size, message = "All clips exported") }
      Result.success(workDataOf("output_uris" to outputs.toTypedArray()))
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
      YoutubeDlEngine.cancel(processId)
      editor.cancel()
      BulkClipBatchState.update { it.copy(running = false, message = "Batch cancelled") }
      throw cancelled
    } catch (error: Throwable) {
      YoutubeDlEngine.cancel(processId)
      editor.cancel()
      val message = error.message ?: "Batch export failed"
      BulkClipBatchState.update { it.copy(running = false, error = message, message = "Export failed") }
      Result.failure(workDataOf("error" to message))
    }
  }

  private fun foregroundInfo(message: String): ForegroundInfo {
    val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL, "KLYRO exports", NotificationManager.IMPORTANCE_LOW))
    val notification = NotificationCompat.Builder(applicationContext, CHANNEL)
      .setSmallIcon(android.R.drawable.stat_sys_download)
      .setContentTitle("KLYRO clip export")
      .setContentText(message)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .build()
    return if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    else ForegroundInfo(NOTIFICATION_ID, notification)
  }

  private fun decode(json: String): List<BulkClipItem> {
    val array = JSONArray(json)
    return (0 until array.length()).map { i ->
      val item = array.getJSONObject(i)
      BulkClipItem(item.getLong("startMs"), item.getLong("endMs"), item.optString("title", "Clip ${i + 1}"), item.optBoolean("muteAudio"), item.optString("sourceUrl").takeIf(String::isNotBlank), item.optBoolean("selected", true))
    }
  }

  companion object {
    private const val CHANNEL = "klyro_bulk_exports"
    private const val NOTIFICATION_ID = 7402

    fun enqueue(context: Context, sourceUrl: String, clips: List<BulkClipItem>): UUID {
      val payload = JSONArray().apply {
        clips.forEach { clip ->
          put(JSONObject().apply {
            put("startMs", clip.startMs); put("endMs", clip.endMs); put("title", clip.title)
            put("muteAudio", clip.muteAudio); put("sourceUrl", clip.sourceUrl.orEmpty()); put("selected", clip.selected)
          })
        }
      }.toString()
      val request = OneTimeWorkRequestBuilder<BulkClipBatchProcessor>()
        .setInputData(workDataOf("source_url" to sourceUrl, "clips_json" to payload))
        .addTag("klyro-bulk-clipper").build()
      WorkManager.getInstance(context).enqueueUniqueWork("klyro-bulk-${request.id}", ExistingWorkPolicy.KEEP, request)
      return request.id
    }
  }
}
