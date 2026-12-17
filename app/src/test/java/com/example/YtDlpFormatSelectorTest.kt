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
    YtDlpFormatSelector.supportedQualities.forEach {
      assertEquals("bv*+ba/b", YtDlpFormatSelector.formatSelector(it))
      assertTrue(YtDlpFormatSelector.formatSelector(it) != "best")
    }
  }

  @Test fun sortsTowardSelectedHeightAndLeavesBestUnsorted() {
    assertEquals("height~360", YtDlpFormatSelector.sortExpression("360p"))
    assertEquals("height~480", YtDlpFormatSelector.sortExpression("480p"))
    assertEquals("height~720", YtDlpFormatSelector.sortExpression("720p"))
    assertEquals("height~1080", YtDlpFormatSelector.sortExpression("1080p"))
    assertNull(YtDlpFormatSelector.sortExpression("Best"))
  }

  @Test fun translatesCommonYoutubeFailures() {
    assertTrue(YtDlpFormatSelector.friendlyError("HTTP Error 403: Forbidden").contains("HTTP 403"))
    assertTrue(YtDlpFormatSelector.friendlyError("PO Token required").contains("verification token"))
    assertTrue(YtDlpFormatSelector.friendlyError("Requested format is not available").contains("Try Best"))
  }
}