package app.notekea.autotest

import java.io.File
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

        val process = ProcessBuilder(
            java,
            "-cp",
            System.getProperty("java.class.path"),
            SmokeDataBuilt::class.java.name
        ).redirectErrorStream(true).start()

        val built = process.inputStream.bufferedReader().readLines().last()
        process.waitFor()

        assertEquals(
            expected = listOf(0, false),
            actual = listOf(process.exitValue(), File(built).parentFile.exists())
        )
    }
}

/** Builds the test data and prints its folder: the process [SmokeDataTest] starts. */
object SmokeDataBuilt {
    @JvmStatic
    fun main(args: Array<String>) {
        println(SmokeData.folder)
    }
}
