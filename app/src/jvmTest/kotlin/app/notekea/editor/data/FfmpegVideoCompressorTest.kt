package app.notekea.editor.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.KtorFileDownloader
import app.notekea.core.download.domain.DownloadError
import app.notekea.editor.domain.CompressError
import app.notekea.editor.domain.CompressStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The compressor with a stand-in for FFmpeg, a shell script: a copy that does not fit or is cancelled is deleted, and a
 * cancelled FFmpeg stops instead of writing on its own. Skipped on Windows, with no shell.
 */
class FfmpegVideoCompressorTest {
    private val root = Files.createTempDirectory("ffmpeg-compressor")
    private val work = root.resolve("work")
    private val source = root.resolve("clip.mov").also { Files.writeString(it, "a video") }

    @Test
    fun `a copy that never fits is deleted, and the compression says it failed`() = whereShellRuns {
        val compressor = compressorWith(TOO_BIG)

        val steps = runBlocking {
            compressor
                .compress(
                    source.toString(),
                    MAX_BYTES
                ).toList()
        }

        assertEquals(
            listOf<Any>(true, emptyList<Path>()),
            listOf(steps.last() is CompressStep.Failed, copiesLeft())
        )
    }

    @Test
    fun `an FFmpeg that fails halfway is not run again, and leaves no copy, though its start would fit`() =
        whereShellRuns {
            val compressor = compressorWith(FAILS_HALFWAY)

            val steps = runBlocking { compressor.compress(source.toString(), MAX_BYTES).toList() }

            assertEquals(
                listOf<Any>(CompressStep.Failed(CompressError.Failed), emptyList<Path>(), listOf("encoded")),
                listOf(steps.last(), copiesLeft(), encodings())
            )
        }

    @Test
    fun `a copy that fits is handed over, though asking for the length ends in an error`() = whereShellRuns {
        val compressor = compressorWith(FITS)

        val steps = runBlocking { compressor.compress(source.toString(), MAX_BYTES).toList() }

        assertEquals(true, steps.last() is CompressStep.Done)
    }

    @Test
    fun `an FFmpeg that cannot start is a failed compression`() = whereShellRuns {
        val compressor = compressorWith(TOO_BIG, isRunnable = false)

        val steps = runBlocking { compressor.compress(source.toString(), MAX_BYTES).toList() }

        assertEquals(listOf<CompressStep>(CompressStep.Failed(CompressError.Failed)), steps)
    }

    // The disk was full and the person was told to check the connection.
    @Test
    fun `an FFmpeg with no room on the disk says so`() {
        val steps = runBlocking {
            compressorOf(FfmpegTool("stand-in", "", Long.MAX_VALUE / 4, PROGRAM))
                .compress(source.toString(), MAX_BYTES)
                .toList()
        }

        val error = (steps.last() as CompressStep.Failed).error as CompressError.ToolUnavailable
        assertEquals(true, error.reason is DownloadError.NotEnoughDisk)
    }

    @Test
    fun `a cancelled compression stops FFmpeg and leaves no copy`() = whereShellRuns {
        val compressor = compressorWith(SLOW_THEN_WRITES)

        runBlocking {
            compressor
                .compress(
                    source = source.toString(),
                    maxBytes = MAX_BYTES
                ).first {
                    it is CompressStep.Compressing
                }
        }

        // The stand-in writes a second line, then its copy a second later: left running, the copy would appear.
        Thread.sleep(LATER_MILLIS)

        assertEquals(emptyList(), copiesLeft())
    }

    @Test
    fun `copies an earlier run left behind are deleted before the first new one`() = whereShellRuns {
        val left = Files.createDirectories(work.resolve("earlier"))
        Files.writeString(left.resolve("clip.mp4"), "a copy never attached")
        val compressor = compressorWith(TOO_BIG)

        runBlocking {
            compressor.compress(source.toString(), MAX_BYTES).toList()
        }

        assertEquals(emptyList(), copiesLeft())
    }

    private fun whereShellRuns(test: () -> Unit) {
        if (File.separatorChar == '\\') return
        test()
    }

    private fun compressorWith(script: String, isRunnable: Boolean = true): FfmpegVideoCompressor {
        val tools = root.resolve("tools")
        val installed = Files.createDirectories(tools.resolve(FfmpegTool.VERSION))
        val program = installed.resolve(PROGRAM)

        Files.writeString(program, script)
        assertTrue(program.toFile().setExecutable(isRunnable))
        Files.writeString(installed.resolve(INSTALLED_MARK), "stand-in")

        return compressorOf(FfmpegTool("stand-in", "", 0, PROGRAM))
    }

    private fun compressorOf(tool: FfmpegTool) = FfmpegVideoCompressor(
        FfmpegInstaller(
            ArchiveInstaller(
                KtorFileDownloader.client(),
                root.resolve("tools"),
                FakeAppDispatchers(Dispatchers.IO)
            ),
            tool
        ),
        work,
        FakeAppDispatchers(Dispatchers.IO)
    )

    // One line for each time the stand-in was asked for a copy.
    private fun encodings(): List<String> = Files.readAllLines(
        root.resolve("tools").resolve(FfmpegTool.VERSION).resolve("$PROGRAM.runs")
    )

    private fun copiesLeft(): List<Path> = if (Files.isDirectory(work)) {
        work.listDirectoryEntries()
    } else {
        emptyList()
    }

    private companion object {
        const val LATER_MILLIS = 2_500L
        const val MAX_BYTES = 1_000L
        const val PROGRAM = "ffmpeg"

        // The file ArchiveInstaller writes once FFmpeg is unpacked.
        const val INSTALLED_MARK = "installed"

        // The last argument is the copy; "-i" alone asks for the length.
        const val TOO_BIG = """#!/bin/sh
for last; do :; done
case "$*" in
  *-progress*) head -c 5000 /dev/zero > "${'$'}last"; echo "out_time_us=5000000" ;;
  *) echo "  Duration: 00:00:10.00, start: 0.000000" ;;
esac
"""

        const val FAILS_HALFWAY = """#!/bin/sh
for last; do :; done
case "$*" in
  *-progress*) echo encoded >> "${'$'}0.runs"; head -c 500 /dev/zero > "${'$'}last"; exit 1 ;;
  *) echo "  Duration: 00:00:10.00, start: 0.000000"; exit 1 ;;
esac
"""

        const val FITS = """#!/bin/sh
for last; do :; done
case "$*" in
  *-progress*) head -c 500 /dev/zero > "${'$'}last" ;;
  *) echo "  Duration: 00:00:10.00, start: 0.000000"; exit 1 ;;
esac
"""

        const val SLOW_THEN_WRITES = """#!/bin/sh
for last; do :; done
case "$*" in
  *-progress*)
    echo "out_time_us=1000000"
    sleep 0.3
    echo "progress=continue"
    sleep 1
    mkdir -p "${'$'}(dirname "${'$'}last")"
    head -c 500 /dev/zero > "${'$'}last"
    ;;
  *) echo "  Duration: 00:00:10.00, start: 0.000000" ;;
esac
"""
    }
}
