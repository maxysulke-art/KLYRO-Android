package com.example

import com.example.data.TranscriptDiskCache
import com.example.data.TranscriptFormatOptions
import com.example.data.TranscriptFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files

class TranscriptDiskCacheTest {
  @Test fun reusesRawCaptionsWhenFormattingTogglesChange() {
    val directory = Files.createTempDirectory("klyro-caption-cache").toFile()
    try {
      val cache = TranscriptDiskCache(directory)
      val raw = """WEBVTT

00:00:01.000 --> 00:00:02.000
[music] First sentence.

00:00:03.000 --> 00:00:04.000
Second [ __ ] sentence.
"""
      cache.write("abcDEF12345", "en", raw)
      val cached = cache.find("abcDEF12345", "en")
      assertNotNull(cached)
      assertEquals(raw, cached!!.rawText)
      assertEquals("First sentence. Second sentence.", TranscriptFormatter.fromCaptionFile(
        cached.rawText, TranscriptFormatOptions(includeTimestamps = false, mergeParagraphs = true,
          keepSoundTags = false, keepCensoredPlaceholders = false)))
      assertEquals(raw, cache.find("abcDEF12345", "en")!!.rawText)
      assertNull(cache.find("differentID123", "en"))
    } finally { directory.deleteRecursively() }
  }
}
