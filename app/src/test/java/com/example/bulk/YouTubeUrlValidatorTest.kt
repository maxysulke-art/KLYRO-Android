package com.example.bulk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeUrlValidatorTest {
  @Test
  fun acceptsStandardVideoUrls() {
    assertTrue(YouTubeUrlValidator.isValid("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    assertTrue(YouTubeUrlValidator.isValid("https://m.youtube.com/watch?feature=share&v=dQw4w9WgXcQ"))
    assertTrue(YouTubeUrlValidator.isValid("http://youtube.com/watch?v=dQw4w9WgXcQ"))
  }

  @Test
  fun acceptsShortsAndShortLinks() {
    assertTrue(YouTubeUrlValidator.isValid("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
    assertTrue(YouTubeUrlValidator.isValid("https://youtu.be/dQw4w9WgXcQ"))
    assertTrue(YouTubeUrlValidator.isValid("https://youtu.be/dQw4w9WgXcQ?t=12"))
  }

  @Test
  fun rejectsNonYouTubeAndUnsupportedLinks() {
    assertFalse(YouTubeUrlValidator.isValid("https://example.com/watch?v=dQw4w9WgXcQ"))
    assertFalse(YouTubeUrlValidator.isValid("https://youtube.com.evil.example/watch?v=dQw4w9WgXcQ"))
    assertFalse(YouTubeUrlValidator.isValid("https://youtube.com/playlist?list=PL1234567890"))
    assertFalse(YouTubeUrlValidator.isValid("https://youtube.com/channel/UC1234567890"))
    assertFalse(YouTubeUrlValidator.isValid("https://youtu.be/not-a-video-id"))
    assertFalse(YouTubeUrlValidator.isValid("ftp://youtu.be/dQw4w9WgXcQ"))
    assertFalse(YouTubeUrlValidator.isValid("not a url"))
  }
}
