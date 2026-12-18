package com.example

import com.example.data.DownloadWorkerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadWorkerStateTest {
  @Test fun cancellationIsAReadableTerminalState() {
    assertEquals("Download cancelled.", DownloadWorkerState.terminalMessage("CANCELLED"))
  }

  @Test fun failureAndSuccessHaveDistinctTerminalStates() {
    assertEquals("Download failed. Copy error details for diagnosis.", DownloadWorkerState.terminalMessage("FAILED"))
    assertEquals("Download complete.", DownloadWorkerState.terminalMessage("SUCCEEDED"))
  }

  @Test fun progressUpdatesAreThrottledToConfiguredInterval() {
    assertTrue(DownloadWorkerState.shouldPublishUpdate(0L, 100L, 1_500L))
    assertFalse(DownloadWorkerState.shouldPublishUpdate(1_000L, 1_400L, 1_500L))
    assertTrue(DownloadWorkerState.shouldPublishUpdate(1_000L, 2_500L, 1_500L))
  }
}
