package com.example

import com.example.data.TranscriptFormatter
import com.example.data.YouTubeUrlNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeTranscriptSafetyTest {
  @Test fun stripsQuotesAndNormalizesShortLink() {
    assertEquals(
      "https://www.youtube.com/watch?v=5gB_xiugdMg",
      YouTubeUrlNormalizer.normalize("'youtu.be/5gB_xiugdMg?si=ixwkdDjl9RS9DASo'")
    )
  }

  @Test fun normalizesMissingSchemeAndMalformedSchemePrefix() {
    assertEquals(
      "https://www.youtube.com/watch?v=abcDEF12345",
      YouTubeUrlNormalizer.normalize("www.youtube.com/watch?v=abcDEF12345")
    )
    assertEquals(
      "https://www.youtube.com/watch?v=abcDEF12345",
      YouTubeUrlNormalizer.normalize("://youtu.be/abcDEF12345?feature=share")
    )
  }

  @Test fun rejectsNonYoutubeHosts() {
    val error = runCatching {
      YouTubeUrlNormalizer.normalize("https://example.com/watch?v=abcDEF12345")
    }.exceptionOrNull()
    assertTrue(error is IllegalArgumentException)
    assertTrue(error?.message.orEmpty().contains("Only YouTube"))
  }

  @Test fun timestampsCannotBeDisabled() {
    val input = """WEBVTT

00:00:01.000 --> 00:00:02.000
First sentence.

00:00:03.000 --> 00:00:04.000
Second sentence.
"""
    assertEquals(
      "[00:01] First sentence.\\n[00:03] Second sentence.",
      TranscriptFormatter.fromCaptionFile(input)
    )
  }
}
