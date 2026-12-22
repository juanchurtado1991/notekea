package app.notekea.editor.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** How a video is fitted under 100 MB (#141): its bit rate, its audio and, when that rate is low, a smaller picture. */
class VideoBitrateTest {
    @Test
    fun `a short video keeps its size, a long one gets less audio and a smaller picture, and FFmpeg fits each system`() {
        val limit = 100_000_000L

        assertEquals(
            listOf<Any?>(
                VideoBitrate(6205, 128, null),
                VideoBitrate(1138, 128, 720),
                VideoBitrate(147, 64, 480),
                "linux-x86_64",
                "macosx-arm64",
                "windows-x86_64",
                null
            ),
            listOf(
                VideoBitrate.of(120.0, limit),
                VideoBitrate.of(600.0, limit),
                VideoBitrate.of(3600.0, limit),
                FfmpegTool.of("linux", "amd64")?.folder,
                FfmpegTool.of("macosx", "aarch64")?.folder,
                FfmpegTool.of("windows", "amd64")?.folder,
                FfmpegTool.of("freebsd", "amd64")
            )
        )
    }
}
