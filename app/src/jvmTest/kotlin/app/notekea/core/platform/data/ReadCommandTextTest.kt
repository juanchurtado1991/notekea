package app.notekea.core.platform.data

import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.io.path.absolutePathString
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** A system tool's answer, read as the appearance settings read it, on real processes of the running Java. */
class ReadCommandTextTest {
    private val java = ProcessHandle.current().info().command().get()

    // The code review of 2026-12-20: a `gsettings` that never answered blocked an IO thread forever.
    @Test
    fun `what a tool prints is read, and a tool that never ends is given up`() {
        val printer = listOf(java, programOf(body = "System.out.print(\"<false>\");"))
        val sleeper = listOf(java, programOf(body = "Thread.sleep(600_000);"))
        val printed = readCommandText(command = printer)

        // Waited for on a thread of its own, as an IO thread runs it, so a read that never gives up fails the test
        // instead of hanging it.
        val waiting = Executors.newSingleThreadExecutor()
        val reading = waiting.submit<String?> { readCommandText(command = sleeper) }
        val stuck = reading.get(WAIT_SECONDS, TimeUnit.SECONDS)
        waiting.shutdown()

        assertEquals(
            expected = listOf("<false>", null),
            actual = listOf(printed, stuck)
        )
    }

    // A one-file Java program, which `java` runs from its source.
    private fun programOf(body: String): String {
        val folder = Files.createTempDirectory("notekea-command")
        val source = folder.resolve("Tool.java")

        source.writeText(
            text = "class Tool { public static void main(String[] a) throws Exception { $body } }"
        )

        return source.absolutePathString()
    }

    private companion object {
        const val WAIT_SECONDS = 30L
    }
}
