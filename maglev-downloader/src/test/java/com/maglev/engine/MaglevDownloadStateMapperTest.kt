package com.maglev.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class MaglevDownloadStateMapperTest {
    private val folder: File = createTempDirectory("klyro-state-test").toFile()

    @Test
    fun queuedUsesNativeHeldBytesForProgress() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "Queued", "size" to 100L, "held" to 5L),
            "dl-1", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Waiting)
        assertEquals(0.05f, (state as MaglevDownloadState.Waiting).progress, 0.0001f)
    }

    @Test
    fun pausedReadsRustTaggedStateAndNativePauseTag() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to mapOf("Paused" to "Network"), "paused_tag" to "wifi_only", "size" to 100L, "held" to 5L),
            "dl-2", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Paused)
        state as MaglevDownloadState.Paused
        assertEquals("wifi_only", state.reason)
        assertEquals(0.05f, state.progress, 0.0001f)
    }

    @Test
    fun downloadingUsesNativeHeldBytesAndReportsTransferSpeed() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "Downloading", "size" to 100L, "held" to 5L, "down_bps" to 20L),
            "dl-3", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Downloading)
        state as MaglevDownloadState.Downloading
        assertEquals(5L, state.downloadedBytes)
        assertEquals(20L, state.speedBps)
        assertEquals(0.05f, state.progress, 0.0001f)
    }

    @Test
    fun rustTaggedErrorStatePreservesNativeErrorDetails() {
        val state = MaglevDownloadStateMapper.map(
            mapOf(
                "state" to mapOf("Error" to "HttpStatus"),
                "error" to mapOf("code" to "HTTP_STATUS", "message" to "Server returned HTTP 403"),
            ),
            "dl-4", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Failed)
        state as MaglevDownloadState.Failed
        assertEquals("HTTP_STATUS", state.code)
        assertEquals("Server returned HTTP 403", state.message)
    }

    @Test
    fun unknownStateFailsClearlyInsteadOfShowingFakeProgress() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "unexpected"),
            "dl-5", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Failed)
        assertEquals("UNKNOWN_STATE", (state as MaglevDownloadState.Failed).code)
    }

    @Test
    fun needsLinkIsAnActionableFailure() {
        val state = MaglevDownloadStateMapper.map(
            mapOf("state" to "NeedsLink"),
            "dl-6", folder, "video.mp4",
        )
        assertTrue(state is MaglevDownloadState.Failed)
        assertEquals("NEEDS_LINK", (state as MaglevDownloadState.Failed).code)
    }
}
