package com.example

import com.example.data.YtDlpFormatSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtDlpFormatSelectorTest {
  @Test fun exposesRequestedQualityChoices() {
    assertEquals(listOf("360p", "480p", "720p", "1080p", "Best"), YtDlpFormatSelector.supportedQualities)
  }

  @Test fun usesNonDeprecatedMuxableSelectorForEveryQuality() {
    assertEquals("bv*[height<=360]+ba/b[height<=360]/best[height<=360]/best", YtDlpFormatSelector.formatSelector("360p"))
    assertEquals("bv*[height<=480]+ba/b[height<=480]/best[height<=480]/best", YtDlpFormatSelector.formatSelector("480p"))
    assertEquals("bv*[height<=720]+ba/b[height<=720]/best[height<=720]/best", YtDlpFormatSelector.formatSelector("720p"))
    assertEquals("bv*[height<=1080]+ba/b[height<=1080]/best[height<=1080]/best", YtDlpFormatSelector.formatSelector("1080p"))
    assertEquals("bv*+ba/b", YtDlpFormatSelector.formatSelector("Best"))
  }

  @Test fun sortsTowardSelectedHeightAndLeavesBestUnsorted() {
    assertEquals("height~360", YtDlpFormatSelector.sortExpression("360p"))
    assertEquals("height~480", YtDlpFormatSelector.sortExpression("480p"))
    assertEquals("height~720", YtDlpFormatSelector.sortExpression("720p"))
    assertEquals("height~1080", YtDlpFormatSelector.sortExpression("1080p"))
    assertNull(YtDlpFormatSelector.sortExpression("Best"))
  }

  @Test fun fallbackFormatIsHeightBoundedAndForbiddenDetectionIsSpecific() {
    assertEquals("best[height<=720]/best", YtDlpFormatSelector.fallbackFormatSelector("720p"))
    assertEquals("best", YtDlpFormatSelector.fallbackFormatSelector("Best"))
    assertTrue(YtDlpFormatSelector.isForbiddenError(IllegalStateException("HTTP Error 403: Forbidden")))
    assertTrue(!YtDlpFormatSelector.isForbiddenError(IllegalStateException("HTTP Error 429")))
  }

  @Test fun translatesCommonYoutubeFailures() {
    assertTrue(YtDlpFormatSelector.friendlyError("HTTP Error 403: Forbidden").contains("HTTP 403"))
    assertTrue(YtDlpFormatSelector.friendlyError("PO Token required").contains("verification token"))
    assertTrue(YtDlpFormatSelector.friendlyError("Requested format is not available").contains("Try Best"))
  }
}