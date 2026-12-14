package com.example

import com.example.model.SampleKlyroCatalog
import com.example.downloader.canonicalizeYouTubeUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun parsesMinuteAndSecondClipTimes() {
    assertEquals(154, SampleKlyroCatalog.parseTimestampToSeconds("02:34") ?: -1)
  }

  @Test
  fun parsesHourMinuteAndSecondClipTimes() {
    assertEquals(3723, SampleKlyroCatalog.parseTimestampToSeconds("01:02:03") ?: -1)
  }

  @Test
  fun rejectsInvalidClipTimesAndOverflow() {
    assertNull(SampleKlyroCatalog.parseTimestampToSeconds("01:60"))
    assertNull(SampleKlyroCatalog.parseTimestampToSeconds("1:2:60"))
    assertNull(SampleKlyroCatalog.parseTimestampToSeconds("-1:00"))
    assertNull(SampleKlyroCatalog.parseTimestampToSeconds("999999999999:00"))
    assertNull(SampleKlyroCatalog.parseTimestampToSeconds("9223372036854775807:00"))
    assertNull(SampleKlyroCatalog.parseTimestampToSeconds(""))
  }
  @Test
  fun canonicalizesShortLinksAndTrackingParameters() {
    assertEquals(
      "https://www.youtube.com/watch?v=abcdefghijk",
      canonicalizeYouTubeUrl("https://youtu.be/abcdefghijk?si=tracking-token"),
    )
  }

  @Test
  fun canonicalizesMobileShortsAndWatchLinks() {
    assertEquals(
      "https://www.youtube.com/watch?v=abcdefghijk",
      canonicalizeYouTubeUrl("https://m.youtube.com/shorts/abcdefghijk?feature=share"),
    )
    assertEquals(
      "https://www.youtube.com/watch?v=abcdefghijk",
      canonicalizeYouTubeUrl("https://www.youtube.com/watch?v=abcdefghijk&si=tracking-token"),
    )
  }

  @Test
  fun rejectsNonYouTubeAndMalformedVideoIds() {
    org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
      canonicalizeYouTubeUrl("https://example.com/watch?v=abcdefghijk")
    }
    org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
      canonicalizeYouTubeUrl("https://youtu.be/short")
    }
  }

}
