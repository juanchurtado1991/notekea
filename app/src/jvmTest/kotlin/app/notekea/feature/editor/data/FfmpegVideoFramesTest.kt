package app.notekea.feature.editor.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.KtorFileDownloader
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class FfmpegVideoFramesTest {
    private val tools = Files.createTempDirectory("ffmpeg-frames")

    @Test
    fun `an FFmpeg that hangs is given up, and one that ends gives its frame`() {
        if (File.separatorChar == '\\') return

        val frame = frameWith("printf frame")

        // On its own thread, so a read that never gives up fails the test instead of hanging it.
        val waiting = Executors.newSingleThreadExecutor()

        val hung = try {
            waiting.submit<String?> { frameWith("exec sleep 600") }.get(WAIT_SECONDS, TimeUnit.SECONDS)
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(listOf("frame", null), listOf(frame, hung))
    }

    @Test
    fun `showing a video before FFmpeg is here downloads nothing and gives no picture`() {
        val asked = AtomicInteger()

        val client = HttpClient(OkHttp) {
            engine {
                addInterceptor {
                    asked.incrementAndGet()
                    throw IOException("The network is not for showing a note")
                }
            }
        }

        val tool = FfmpegTool("stand-in", "", 1, PROGRAM)
        val frame = runBlocking { framesOf(tool, client).frameAt("clip.mov", 0) }

        assertEquals(null to 0, frame to asked.get())
    }

    private fun frameWith(command: String): String? {
        val installed = Files.createDirectories(tools.resolve(FfmpegTool.VERSION))
        val program = installed.resolve(PROGRAM)
        Files.writeString(program, "#!/bin/sh\n$command\n")
        assertTrue(program.toFile().setExecutable(true))
        Files.writeString(installed.resolve(INSTALLED_MARK), "stand-in")

        return runBlocking {
            framesOf(FfmpegTool("stand-in", "", 0, PROGRAM)).frameAt("clip.mov", 0)
        }?.decodeToString()
    }

    private fun framesOf(tool: FfmpegTool, client: HttpClient = KtorFileDownloader.client()) = FfmpegVideoFrames(
        FfmpegInstaller(
            ArchiveInstaller(
                client,
                tools,
                FakeAppDispatchers(Dispatchers.IO)
            ),
            tool
        ),
        FakeAppDispatchers(Dispatchers.IO)
    )

    private companion object {
        const val PROGRAM = "ffmpeg"
        const val WAIT_SECONDS = 30L

        const val INSTALLED_MARK = "installed"
    }
}
