package com.example

import com.example.model.ClipLineParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipLineParserTest {
  @Test fun parsesKeepAndMuteRowsCheckedByDefault() {
    val result = ClipLineParser.parse(
      "https://youtu.be/abcdefghi | 00:12 | 00:28 | KEEP | Intro\n" +
        "https://www.youtube.com/shorts/abcdefgh | 01:02 | 01:10 | MUTE | Reaction"
    )
    assertEquals(2, result.clips.size)
    assertTrue(result.errors.isEmpty())
    assertEquals("KEEP", result.clips[0].audioMode)
    assertTrue(result.clips.all { it.selected })
    assertEquals(70L, result.clips[1].startSeconds)
  }

  @Test fun rejectsBadTimestampAndMode() {
    val result = ClipLineParser.parse("https://youtu.be/abcdefghi | 00:70 | 00:80 | SOUND | Broken")
    assertTrue(result.clips.isEmpty())
    assertEquals(1, result.errors.size)
  }
}
