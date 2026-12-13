package com.maglev.engine

import com.maglev.engine.storage.StreamMuxer
import com.maglev.engine.util.Json
import com.maglev.engine.videosites.VideoHosts
import com.maglev.engine.videosites.VideoSiteInfo
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class MaglevDownloaderUnitTest {

    @Test
    fun jsonSnakeifyAndCamelizeRoundTrip() {
        val snake = Json.snakeify(
            mapOf(
                "pageUrl" to "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                "extractAudio" to true,
                "streamChunks" to 4,
            ),
        ) as Map<*, *>
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", snake["page_url"])
        assertEquals(true, snake["extract_audio"])
        assertEquals(4, snake["stream_chunks"])
    }

    @Test
    fun videoSiteInfoBuildsVideoAndAudioOptions() {
        val trimmed = JSONObject().apply {
            put("id", "abc123XYZ00")
            put("title", "Sample Clip")
            put("uploader", "Creator")
            put("duration", 42.0)
            put("extractor_key", "Youtube")
            put(
                "formats",
                JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("format_id", "137")
                            put("url", "https://example.com/video1080.mp4")
                            put("ext", "mp4")
                            put("vcodec", "avc1.640028")
                            put("acodec", "none")
                            put("height", 1080)
                            put("width", 1920)
                            put("filesize", 12_000_000L)
                            put("protocol", "https")
                        },
                    )
                    put(
                        JSONObject().apply {
                            put("format_id", "140")
                            put("url", "https://example.com/audio.m4a")
                            put("ext", "m4a")
                            put("vcodec", "none")
                            put("acodec", "mp4a.40.2")
                            put("abr", 128.0)
                            put("filesize", 1_500_000L)
                            put("protocol", "https")
                        },
                    )
                },
            )
        }

        val info = VideoSiteInfo.build(trimmed)
        assertEquals("Sample Clip", info.title)
        assertTrue(info.options.any { it.height == 1080 && !it.audioOnly && it.audio != null })
        assertTrue(info.options.any { it.audioOnly })

        val hdOption = info.options.first { it.height == 1080 && !it.audioOnly }
        val opts = VideoSiteInfo.addOptions(
            info = info,
            o = hdOption,
            pageUrl = "https://www.youtube.com/watch?v=abc123XYZ00",
            folder = "/tmp/out",
        )
        assertNotNull(opts["parts"])
        assertEquals("/tmp/out", opts["folder"])
        assertTrue(StreamMuxer.canJoinCodecs("avc1.640028", "mp4a.40.2"))
        assertFalse(StreamMuxer.canJoinCodecs("avc1.640028", "opus"))
    }

    @Test
    fun videoHostsExtractsYouTubeIds() {
        assertEquals("dQw4w9WgXcQ", VideoHosts.youTubeId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", VideoHosts.youTubeId("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals("abc_123-XYZ", VideoHosts.youTubeId("https://www.youtube.com/shorts/abc_123-XYZ"))
    }

    @Test
    fun muxTrackerDoesNotRememberJobUntilRequiredPathsExist() {
        val dir = createTempDirectory("mux-missing-paths").toFile()
        try {
            val tracker = MuxTracker()
            val incomplete = listOf(mapOf("id" to "dl-2", "state" to "verifying", "mux_needed" to true))
            assertTrue(tracker.claim(incomplete).isEmpty())

            val complete = listOf(mapOf(
                "id" to "dl-2", "state" to "verifying", "mux_needed" to true,
                "folder" to dir.absolutePath, "name" to "ready.mp4"
            ))
            assertEquals(1, tracker.claim(complete).size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun muxRunnerContainsFinishCallbackFailureAndRemovesNewOutput() {
        val dir = createTempDirectory("mux-finish-failure").toFile()
        try {
            val video = File(dir, "clip.mp4.video.part").apply { writeBytes(byteArrayOf(1)) }
            val audio = File(dir, "clip.mp4.audio.part").apply { writeBytes(byteArrayOf(1)) }
            val job = MuxJob("dl-3", dir.absolutePath, "clip.mp4")
            val outcome = MuxRunner.run(
                job = job,
                mux = { _, _, output -> output.writeBytes(byteArrayOf(1, 2, 3)) },
                finish = { _, _, _ -> throw IllegalStateException("JNI unavailable") },
            )
            assertEquals(MuxOutcome.NOT_REPORTED, outcome)
            assertFalse(job.output.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun muxTrackerClaimsWaitingJobOnceAndMuxRunnerReportsFailureOnMissingParts() {
        val dir = createTempDirectory("mux-test").toFile()
        try {
            val tracker = MuxTracker()
            val snapshot = listOf(
                mapOf(
                    "id" to "dl-1",
                    "state" to "verifying",
                    "mux_needed" to true,
                    "folder" to dir.absolutePath,
                    "name" to "clip.mp4",
                    "extract_audio" to false,
                    "remux_to_mp4" to false,
                ),
            )
            val firstClaim = tracker.claim(snapshot)
            assertEquals(1, firstClaim.size)
            assertEquals(0, tracker.claim(snapshot).size)

            var reportedOk: Boolean? = null
            val outcome = MuxRunner.run(
                job = firstClaim.first(),
                mux = { _, _, _ -> },
                finish = { _, ok, _ ->
                    reportedOk = ok
                    true
                },
            )
            assertEquals(MuxOutcome.FAILED_REPORTED, outcome)
            assertEquals(false, reportedOk)
        } finally {
            dir.deleteRecursively()
        }
    }
}
