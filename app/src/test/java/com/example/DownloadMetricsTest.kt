package com.example

import com.example.model.DownloadMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadMetricsTest {
  @Test
  fun parsesCommonTimeFormats() {
    assertEquals(12L, DownloadMetrics.parseTimeSeconds("12"))
    assertEquals(83L, DownloadMetrics.parseTimeSeconds("01:23"))
    assertEquals(3723L, DownloadMetrics.parseTimeSeconds("01:02:03"))
  }

  @Test
  fun rejectsInvalidTimeValues() {
    assertNull(DownloadMetrics.parseTimeSeconds(""))
    assertNull(DownloadMetrics.parseTimeSeconds("1:75"))
    assertNull(DownloadMetrics.parseTimeSeconds("1:02:75"))
    assertNull(DownloadMetrics.parseTimeSeconds("a:b"))
  }

  @Test
  fun formatsYtDlpTimeAndAverageSpeed() {
    assertEquals("01:01:01", DownloadMetrics.toYtDlpTime(3661))
    assertEquals(2.0, DownloadMetrics.averageMegabytesPerSecond(2L * 1024L * 1024L, 1000L), 0.0001)
  }
}
