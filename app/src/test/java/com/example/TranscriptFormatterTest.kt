package com.example

import com.example.data.TranscriptFormatter
import com.example.data.TranscriptFormatOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptFormatterTest {
  @Test
  fun formatsVttAsTimestampedPlainText() {
    val vtt = """WEBVTT

00:00:01.000 --> 00:00:02.500
Hello <b>world</b>.

00:01:03.000 --> 00:01:04.000
Second line.
"""
    assertEquals("[00:01] Hello world.\n[01:03] Second line.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun formatsVttWithoutHours() {
    val vtt = """WEBVTT

01:23.000 --> 01:24.000
Short timestamp.
"""
    assertEquals("[01:23] Short timestamp.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun preservesHoursWhenPresent() {
    val vtt = """WEBVTT

01:02:03.000 --> 01:02:04.000
Long video.
"""
    assertEquals("[01:02:03] Long video.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun formatsYoutubeJson3() {
    val json = """{"events":[{"tStartMs":65000,"segs":[{"utf8":"Hello "},{"utf8":"there"}]}]}"""
    assertEquals("[01:05] Hello there", TranscriptFormatter.fromCaptionFile(json))
  }
  @Test
  fun formatsSrtAndRemovesMarkup() {
    val srt = """1
00:00:01,000 --> 00:00:02,000
<c>First <b>caption</b>.</c>

2
00:00:02,000 --> 00:00:03,000
Second caption.
"""
    assertEquals("[00:01] First caption.\n[00:02] Second caption.", TranscriptFormatter.fromCaptionFile(srt))
  }

  @Test
  fun removesRepeatedAdjacentCaptionLines() {
    val vtt = """WEBVTT

00:00:01.000 --> 00:00:02.000
Repeated line.

00:00:02.000 --> 00:00:03.000
Repeated line.
"""
    assertEquals("[00:01] Repeated line.\n[00:02] Repeated line.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun collapsesRollingAutoCaptionOverlapToFinalPhrase() {
    val vtt = """WEBVTT

00:00:01.000 --> 00:00:02.000
I think

00:00:02.000 --> 00:00:03.000
I think this

00:00:03.000 --> 00:00:04.000
I think this is useful.
"""
    assertEquals("[00:01] I think\n[00:02] I think this\n[00:03] I think this is useful.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun collapsesRepeatedSpeakerMarkers() {
    val vtt = """WEBVTT

00:00:01.000 --> 00:00:02.000
>> >> >> Hello there.
"""
    assertEquals("[00:01] >> Hello there.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun repeatedSpeakerTurnMarkerAppearsOnlyAtStartOfTurn() {
    val vtt = """WEBVTT

00:00:01.000 --> 00:00:02.000
>> Hello

00:00:02.000 --> 00:00:03.000
>> there.
"""
    assertEquals("[00:01] >> Hello\n[00:02] there.", TranscriptFormatter.fromCaptionFile(vtt))
  }

  @Test
  fun soundAndCensoredTagsCanBeRemovedIndependently() {
    val input = """WEBVTT

00:00:01.000 --> 00:00:02.000
[music] That was [ __ ] funny. [laughter]
"""
    val output = TranscriptFormatter.fromCaptionFile(
      input,
      TranscriptFormatOptions(keepSoundTags = false, keepCensoredPlaceholders = false)
    )
    assertEquals("[00:01] That was funny.", output)
  }

  @Test
  fun supportsMergedParagraphsWithoutTimestamps() {
    val input = """WEBVTT

00:00:01.000 --> 00:00:02.000
First sentence.

00:00:03.000 --> 00:00:04.000
Second sentence.
"""
    assertEquals(
      "First sentence. Second sentence.",
      TranscriptFormatter.fromCaptionFile(input, TranscriptFormatOptions(includeTimestamps = false, mergeParagraphs = true))
    )
  }

  @Test
  fun preservesTimestampsWhenParagraphsAreMerged() {
    val input = """WEBVTT\n\n00:00:01.000 --> 00:00:02.000\nFirst sentence.\n\n00:00:03.000 --> 00:00:04.000\nSecond sentence.\n"""
    assertEquals(
      "[00:01] First sentence. [00:03] Second sentence.",
      TranscriptFormatter.fromCaptionFile(input, TranscriptFormatOptions(includeTimestamps = true, mergeParagraphs = true))
    )
  }

}
