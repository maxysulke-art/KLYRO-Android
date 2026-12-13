package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubePlannerDefaultsTest {
    @Test
    fun defaultPlannerRangeIsEighteenToFiftyFourSeconds() {
        val state = YouTubePlannerState()
        assertEquals("00:18", state.startTimestamp)
        assertEquals("00:54", state.endTimestamp)
        assertEquals(18, SampleKlyroCatalog.parseTimestampToSeconds(state.startTimestamp))
        assertEquals(54, SampleKlyroCatalog.parseTimestampToSeconds(state.endTimestamp))
    }

    @Test
    fun secondsAreAlwaysFormattedAsZeroPaddedMinutesAndSeconds() {
        assertEquals("00:18", SampleKlyroCatalog.formatSeconds(18))
        assertEquals("00:54", SampleKlyroCatalog.formatSeconds(54))
    }
}
