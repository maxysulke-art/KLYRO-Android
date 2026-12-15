package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

data class SavedTranscript(val uri: Uri, val displayName: String, val savedPath: String)

object TranscriptFileExporter {
  fun save(context: Context, transcript: String, videoId: String = "video"): SavedTranscript {
    require(transcript.isNotBlank()) { "There is no transcript to save." }
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "video" }
    val fileName = "KLYRO_Transcript_$safeId.txt"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KLYRO/Exports/")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: throw IOException("Android could not create the transcript file.")
      try {
        resolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(transcript) }
          ?: throw IOException("Could not open the transcript export.")
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        return SavedTranscript(uri, fileName, "Download/KLYRO/Exports/$fileName")
      } catch (error: Exception) {
        resolver.delete(uri, null, null)
        throw error
      }
    }

    val directory = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "KLYRO/Exports")
    if (!directory.exists() && !directory.mkdirs()) throw IOException("Could not create app Downloads/Exports folder.")
    val file = File(directory, fileName)
    file.writeText(transcript, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return SavedTranscript(uri, fileName, file.absolutePath)
  }

  fun createShareIntent(context: Context, saved: SavedTranscript): Intent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, saved.displayName)
      putExtra(Intent.EXTRA_STREAM, saved.uri)
      clipData = android.content.ClipData.newUri(context.contentResolver, saved.displayName, saved.uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
