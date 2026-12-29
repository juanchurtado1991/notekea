package app.notekea.editor.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.KtorFileDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A video's frame, with a shell script standing in for FFmpeg. Skipped on Windows, with no shell. */
class FfmpegVideoFramesTest {
    private val tools = Files.createTempDirectory("ffmpeg-frames")

    // The wait for FFmpeg began once it had closed its output, which one that hangs never does.
    @Test
    fun `an FFmpeg that hangs is given up, and one that ends gives its frame`() {
        if (File.separatorChar == '\\') return

        val frame = frameWith("printf frame")

        // On a thread of its own, so a read that never gives up fails the test instead of hanging it.
        val waiting = Executors.newSingleThreadExecutor()

        val hung = try {
            waiting.submit<String?> { frameWith("exec sleep 600") }.get(WAIT_SECONDS, TimeUnit.SECONDS)
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(listOf("frame", null), listOf(frame, hung))
    }

    private fun frameWith(command: String): String? {
        val installed = Files.createDirectories(tools.resolve(FfmpegTool.VERSION))
        val program = installed.resolve(PROGRAM)
        Files.writeString(program, "#!/bin/sh\n$command\n")
        assertTrue(program.toFile().setExecutable(true))
        Files.writeString(installed.resolve(INSTALLED_MARK), "stand-in")

        val frames = FfmpegVideoFrames(
            FfmpegInstaller(
                ArchiveInstaller(
                    KtorFileDownloader.client(),
                    tools,
                    FakeAppDispatchers(Dispatchers.IO)
                ),
                FfmpegTool("stand-in", "", 0, PROGRAM)
            ),
            FakeAppDispatchers(Dispatchers.IO)
        )

        return runBlocking { frames.frameAt("clip.mov", 0) }?.decodeToString()
    }

    private companion object {
        const val PROGRAM = "ffmpeg"
        const val WAIT_SECONDS = 30L

        // The file ArchiveInstaller writes once FFmpeg is unpacked.
        const val INSTALLED_MARK = "installed"
    }
}
