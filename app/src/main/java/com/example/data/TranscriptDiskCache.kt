package com.example.data

import java.io.File
import java.io.IOException

data class CachedTranscriptTrack(val track: String, val rawText: String)

/** Disk cache stores raw caption payloads; cleanup options are deliberately not part of its key. */
class TranscriptDiskCache(private val directory: File) {
  fun read(videoId: String, track: String): String? =
    cacheFile(videoId, track).takeIf { it.isFile && it.length() > 0L }?.readText(Charsets.UTF_8)

  fun find(videoId: String, requestedLanguage: String): CachedTranscriptTrack? {
    val id = safePart(videoId)
    val files = directory.listFiles()?.filter {
      it.isFile && it.name.startsWith("$id-") && it.extension == "vtt"
    }.orEmpty()
    val candidate = if (requestedLanguage == "auto") files.maxByOrNull { it.lastModified() }
    else {
      val language = safePart(requestedLanguage).lowercase()
      files.firstOrNull {
        it.name.substringAfter("$id-").removeSuffix(".vtt").lowercase()
          .let { track -> track == language || track.startsWith("$language-") }
      }
    } ?: return null
    return CachedTranscriptTrack(candidate.name.substringAfter("$id-").removeSuffix(".vtt"),
      candidate.readText(Charsets.UTF_8))
  }

  fun write(videoId: String, track: String, rawText: String) {
    require(rawText.isNotBlank()) { "Cannot cache an empty transcript." }
    if (!directory.exists() && !directory.mkdirs()) throw IOException("Could not create transcript cache folder.")
    val target = cacheFile(videoId, track)
    val temporary = File(directory, target.name + ".tmp")
    try {
      temporary.writeText(rawText, Charsets.UTF_8)
      if (!temporary.renameTo(target)) {
        target.delete()
        if (!temporary.renameTo(target)) throw IOException("Could not finalize cached transcript.")
      }
    } finally { temporary.delete() }
  }

  private fun cacheFile(videoId: String, track: String) =
    File(directory, safePart(videoId) + "-" + safePart(track) + ".vtt")

  private fun safePart(value: String) =
    value.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").take(80).ifBlank { "unknown" }
}
