package com.maglev.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class MaglevDownloadStateMapperTest {
    private val folder: File = createTempDirectory("klyro-state-test").toFile()

    @Test
    fun queuedDoesNotMasqueradeAsDownloading() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "queued", "size" to 100L, "downloaded" to 5L),
            "dl-1", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Waiting)
        assertEquals(0.05f, (state as MaglevDownloadState.Waiting).progress, 0.0001f)
    }

    @Test
    fun pausedPreservesReasonAndProgress() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "paused", "paused_by" to "wifi_only", "size" to 100L, "downloaded" to 5L),
            "dl-2", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Paused)
        state as MaglevDownloadState.Paused
        assertEquals("wifi_only", state.reason)
        assertEquals(0.05f, state.progress, 0.0001f)
    }

    @Test
    fun onlyDownloadingStateReportsTransferSpeed() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "downloading", "size" to 100L, "downloaded" to 5L, "down_bps" to 20L),
            "dl-3", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Downloading)
        assertEquals(20L, (state as MaglevDownloadState.Downloading).speedBps)
    }

    @Test
    fun unknownStateFailsClearlyInsteadOfShowingFakeProgress() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "unexpected"),
            "dl-4", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Failed)
        assertEquals("UNKNOWN_STATE", (state as MaglevDownloadState.Failed).code)
    }

    @Test
    fun needsLinkIsAnActionableFailure() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "needs_link"),
            "dl-5", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Failed)
        assertEquals("NEEDS_LINK", (state as MaglevDownloadState.Failed).code)
    }
}
