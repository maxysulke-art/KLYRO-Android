package com.example.data

/** Small deterministic state reducer used by the transcript workflow and its tests. */
enum class TranscriptExtractionPhase { IDLE, VALIDATING, CHECKING_CAPTIONS, FORMATTING, READY, CANCELLED, TIMED_OUT, FAILED }

object TranscriptExtractionState {
  fun cancel(current: TranscriptExtractionPhase): TranscriptExtractionPhase =
    if (current in setOf(TranscriptExtractionPhase.READY, TranscriptExtractionPhase.FAILED, TranscriptExtractionPhase.TIMED_OUT)) current
    else TranscriptExtractionPhase.CANCELLED

  fun timeout(current: TranscriptExtractionPhase): TranscriptExtractionPhase =
    if (current in setOf(TranscriptExtractionPhase.READY, TranscriptExtractionPhase.CANCELLED, TranscriptExtractionPhase.FAILED)) current
    else TranscriptExtractionPhase.TIMED_OUT
}
