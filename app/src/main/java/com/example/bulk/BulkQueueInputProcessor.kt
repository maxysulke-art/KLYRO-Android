package com.example.bulk

data class BulkQueueInputResult(
  val validUrls: List<String>,
  val invalidCount: Int,
)

/** Pure input parsing so queue behavior can be unit-tested without Android or Room. */
object BulkQueueInputProcessor {
  fun parse(
    rawText: String,
    existingUrls: Set<String> = emptySet(),
    isValid: (String) -> Boolean = YouTubeUrlValidator::isValid,
  ): BulkQueueInputResult {
    val seen = existingUrls.toMutableSet()
    val valid = mutableListOf<String>()
    var invalid = 0

    rawText.lineSequence().map(String::trim).filter(String::isNotEmpty).forEach { url ->
      if (!isValid(url)) {
        invalid++
      } else if (seen.add(url)) {
        valid += url
      }
    }
    return BulkQueueInputResult(validUrls = valid, invalidCount = invalid)
  }
}
