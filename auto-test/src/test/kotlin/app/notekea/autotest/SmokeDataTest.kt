package app.notekea.autotest

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class SmokeDataTest {
    @Test
    fun `the test data a process built is gone when it ends`() {
        val java = File(System.getProperty("java.home"), "bin/java").path

        // The classpath goes in a file: Windows limits a command line to 32,000 characters.
        val classpath = File.createTempFile("smoke-data-classpath", ".txt").apply {
            writeText("-cp \"${System.getProperty("java.class.path").replace("\\", "/")}\"")
            deleteOnExit()
        }

        val process = ProcessBuilder(java, "@${classpath.path}", SmokeDataBuilt::class.java.name)
            .redirectErrorStream(true)
            .start()

        val isDone = process.waitFor(BUILT_SECONDS, TimeUnit.SECONDS)
        val printed = process.inputStream.bufferedReader().readLines()

        // The folder is the line under the temp folder, so a line printed later is never taken for it.
        val temp = File(System.getProperty("java.io.tmpdir")).canonicalPath

        val built = printed.last {
            it.startsWith(temp) || it.contains(TEMP_PREFIX)
        }

        assertEquals(listOf(true, 0, false), listOf(isDone, process.exitValue(), File(built).parentFile.exists()))
    }

    private companion object {
        const val BUILT_SECONDS = 120L
        const val TEMP_PREFIX = "notekea-auto-test"
    }
}

object SmokeDataBuilt {
    @JvmStatic
    fun main(args: Array<String>) {
        println(SmokeData.folder)
    }
}
