package com.example.bulk

import org.junit.Assert.assertEquals
import org.junit.Test

class BulkQueueInputProcessorTest {
  private val validUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
  private val otherValidUrl = "https://youtu.be/aqz-KE-bpKQ"

  @Test
  fun addsValidLinks() {
    val result = BulkQueueInputProcessor.parse(validUrl) { it == validUrl }
    assertEquals(listOf(validUrl), result.validUrls)
    assertEquals(0, result.invalidCount)
  }

  @Test
  fun countsInvalidNonEmptyLines() {
    val result = BulkQueueInputProcessor.parse("$validUrl\nnot-a-link") { it == validUrl }
    assertEquals(listOf(validUrl), result.validUrls)
    assertEquals(1, result.invalidCount)
  }

  @Test
  fun removesDuplicatesWithinInputAndExistingQueue() {
    val result = BulkQueueInputProcessor.parse(
      "$validUrl\n$validUrl\n$otherValidUrl",
      existingUrls = setOf(otherValidUrl),
      isValid = { true },
    )
    assertEquals(listOf(validUrl), result.validUrls)
    assertEquals(0, result.invalidCount)
  }

  @Test
  fun ignoresEmptyLines() {
    val result = BulkQueueInputProcessor.parse("\n  \n\t\n") { false }
    assertEquals(emptyList<String>(), result.validUrls)
    assertEquals(0, result.invalidCount)
  }
}
