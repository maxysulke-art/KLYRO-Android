package com.example

import com.example.data.TranscriptFormatOptions
import com.example.data.TranscriptFormatter
import com.example.data.YouTubeUrlNormalizer
import com.example.data.TranscriptExtractionPhase
import com.example.data.TranscriptExtractionState
import com.example.data.ErrorDetailsFormatter
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeTranscriptSafetyTest {
  @Test fun stripsQuotesAndNormalizesShortLink() {
    assertEquals(
      "https://www.youtube.com/watch?v=5gB_xiugdMg",
      YouTubeUrlNormalizer.normalize("'youtu.be/5gB_xiugdMg?si=ixwkdDjl9RS9DASo")
    )
  }

  @Test fun normalizesMissingSchemeAndMalformedSchemePrefix() {
    assertEquals("https://www.youtube.com/watch?v=abcDEF12345",
      YouTubeUrlNormalizer.normalize("www.youtube.com/watch?v=abcDEF12345"))
    assertEquals("https://www.youtube.com/watch?v=abcDEF12345",
      YouTubeUrlNormalizer.normalize("://youtu.be/abcDEF12345?feature=share"))
  }

  @Test fun stripsQuotesAndMalformedSchemePrefixes() {
    assertEquals("https://www.youtube.com/watch?v=abcDEF12345",
      YouTubeUrlNormalizer.normalize("'://youtu.be/abcDEF12345?feature=share'"))
    assertEquals("https://www.youtube.com/watch?v=abcDEF12345",
      YouTubeUrlNormalizer.normalize("'https://www.youtube.com/watch?v=abcDEF12345'"))
  }

  @Test fun fullErrorFormattingDoesNotTruncateLongDiagnostics() {
    val error = IOException("diagnostic-" + "x".repeat(12_000))
    val formatted = ErrorDetailsFormatter.format(error)
    assertTrue(formatted.length > 12_000)
    assertTrue(formatted.contains("diagnostic-"))
    assertTrue(formatted.endsWith("x".repeat(12_000)))
  }

  @Test fun rejectsNonYoutubeHosts() {
    val error = runCatching { YouTubeUrlNormalizer.normalize("https://example.com/watch?v=abcDEF12345") }.exceptionOrNull()
    assertTrue(error is IllegalArgumentException)
    assertTrue(error?.message.orEmpty().contains("Only YouTube"))
  }

  @Test fun collapsesRollingCaptionOverlapAndSpeakerPrefix() {
    val input = """
      WEBVTT

      00:00:00.000 --> 00:00:01.000
      Hello there

      00:00:00.500 --> 00:00:02.000
      Hello there everyone

      00:00:02.000 --> 00:00:03.000
      >> >> Speaker says [music] [ __ ]
    """.trimIndent()
    val output = TranscriptFormatter.fromCaptionFile(
      input, TranscriptFormatOptions(includeTimestamps = false, keepSoundTags = false, keepCensoredPlaceholders = false)
    )
    assertTrue(output.contains("Hello there everyone"))
    assertTrue(output.contains(">> Speaker says"))
    assertTrue(!output.contains("[music]"))
    assertTrue(!output.contains("[ __ ]"))
  }
  @Test fun cancellationMovesActiveExtractionToCancelled() {
    assertEquals(TranscriptExtractionPhase.CANCELLED,
      TranscriptExtractionState.cancel(TranscriptExtractionPhase.CHECKING_CAPTIONS))
    assertEquals(TranscriptExtractionPhase.READY,
      TranscriptExtractionState.cancel(TranscriptExtractionPhase.READY))
  }

  @Test fun timeoutMovesActiveExtractionToTimedOutAndDoesNotOverrideTerminalState() {
    assertEquals(TranscriptExtractionPhase.TIMED_OUT,
      TranscriptExtractionState.timeout(TranscriptExtractionPhase.FORMATTING))
    assertEquals(TranscriptExtractionPhase.CANCELLED,
      TranscriptExtractionState.timeout(TranscriptExtractionPhase.CANCELLED))
  }
}
