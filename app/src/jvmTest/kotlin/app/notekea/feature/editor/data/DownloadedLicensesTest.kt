package app.notekea.feature.editor.data

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains

class DownloadedLicensesTest {
    @Test
    fun `the licences name the FFmpeg that is downloaded and where its source is`() {
        val (ffmpeg, presets) = FfmpegTool.VERSION.split("-")
        val licenses = File("packaging/licenses/downloaded.txt").readText()

        assertContains(licenses, "https://ffmpeg.org/releases/ffmpeg-$ffmpeg.tar.xz")
        assertContains(licenses, "https://github.com/bytedeco/javacpp-presets/tree/$presets/ffmpeg")
    }
}
