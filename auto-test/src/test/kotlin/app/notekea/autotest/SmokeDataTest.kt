package app.notekea.autotest

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's PC of 2026-12-11 spent 12 s emptying its temp folder while it started: each Auto-Test process left
 * its copy of the test data there, 10,000 files. A process that built the data leaves nothing when it ends.
 */
class SmokeDataTest {
    @Test
    fun `the test data a process built is gone when it ends`() {
        val java = File(System.getProperty("java.home"), "bin/java").path

        // The classpath in a file: on Windows a command line holds 32,000 characters, fewer than it has.
        val classpath = File.createTempFile("smoke-data-classpath", ".txt").apply {
            writeText(text = "-cp \"${System.getProperty("java.class.path").replace("\\", "/")}\"")
            deleteOnExit()
        }

        val process = ProcessBuilder(java, "@${classpath.path}", SmokeDataBuilt::class.java.name)
            .redirectErrorStream(true)
            .start()

        val isDone = process.waitFor(BUILT_SECONDS, TimeUnit.SECONDS)
        val printed = process.inputStream.bufferedReader().readLines()

        // Its folder is the one printed under the temp folder, so a line printed after it is never taken for it.
        val temp = File(System.getProperty("java.io.tmpdir")).canonicalPath

        val built = printed.last {
            it.startsWith(prefix = temp) || it.contains(other = TEMP_PREFIX)
        }

        assertEquals(
            expected = listOf(true, 0, false),
            actual = listOf(isDone, process.exitValue(), File(built).parentFile.exists())
        )
    }

    private companion object {
        const val BUILT_SECONDS = 120L
        const val TEMP_PREFIX = "notekea-auto-test"
    }
}

/** Builds the test data and prints its folder: the process [SmokeDataTest] starts. */
object SmokeDataBuilt {
    @JvmStatic
    fun main(args: Array<String>) {
        println(SmokeData.folder)
    }
}
