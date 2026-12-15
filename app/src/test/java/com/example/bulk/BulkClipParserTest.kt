package com.example.bulk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkClipParserTest {
  @Test fun parsesTenClipsAndDeduplicatesCheatSheet() {
    val markdown = """
      https://youtu.be/abcdefghijk
      ## Section 1 — Retention clips
      **#1 — 19:57 – 20:03 (6s) | Score: 9.0/10**
      What Happens: The surprising reveal
      Text Hooks: "Wait for the reveal"
      B-Roll | Mute audio
      **#2 — 31:19 - 31:29 (10s)**
      The Moment: Creator explains the trick
      Clean audio | Spoken
      **#3 — 00:42:10 – 00:42:18**
      PHONK transition, muted
      **#4 — 04:10 - 04:19**
      Funny spoken reaction
      **#5 — 05:20 - 05:28**
      B-Roll muted
      **#6 — 06:30 - 06:39**
      TJR Campaign clean audio
      **#7 — 07:40 - 07:49**
      Mute audio B-Roll
      **#8 — 08:50 - 08:59**
      Spoken explanation
      **#9 — 10:00 - 10:09**
      PHONK muted
      **#10 — 11:10 - 11:20**
      Funny clean audio
      ## Quick-Cut Cheat Sheet
      | B-Roll #1 | 19:57 – 20:03 |
      | TJR #2 | 31:19 – 31:29 |
    """.trimIndent()

    val result = BulkClipParser.parse(markdown)
    assertEquals("https://youtu.be/abcdefghijk", result.sourceUrl)
    assertEquals(10, result.clips.size)
    assertEquals(19 * 60_000L + 57_000L, result.clips.first().startMs)
    assertEquals(20 * 60_000L + 3_000L, result.clips.first().endMs)
    assertTrue(result.clips.first().muteAudio)
    assertFalse(result.clips[1].muteAudio)
    assertNotNull(result.clips.first().title)
  }

  @Test fun usesFallbackUrlAndSupportsHours() {
    val result = BulkClipParser.parse("Clip 1: 1:02:03 – 1:02:09 | Clean audio", "https://youtube.com/watch?v=abcdefghijk")
    assertEquals("https://youtube.com/watch?v=abcdefghijk", result.sourceUrl)
    assertEquals(1, result.clips.size)
    assertEquals(3_723_000L, result.clips.single().startMs)
    assertEquals(3_729_000L, result.clips.single().endMs)
    assertFalse(result.clips.single().muteAudio)
  }
}
