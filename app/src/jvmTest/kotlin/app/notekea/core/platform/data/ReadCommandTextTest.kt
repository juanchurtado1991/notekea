package app.notekea.core.platform.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.platform.domain.OperatingSystem.LINUX
import kotlinx.coroutines.test.StandardTestDispatcher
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

        val stuck = try {
            reading.get(WAIT_SECONDS, TimeUnit.SECONDS)
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(
            expected = listOf("<false>", null),
            actual = listOf(printed, stuck)
        )
    }

    // The audit of 2026-12-21: the test above passed with either setting's default reader put back to one with no
    // timeout. Each reads through its own default here, so a default that never gives up fails it.
    @Test
    fun `reduce motion and the accent color give up on a tool that never ends`() {
        val sleeper = listOf(java, programOf(body = "Thread.sleep(600_000);"))
        val dispatchers = FakeAppDispatchers(dispatcher = StandardTestDispatcher())

        val readers = listOf(
            CommandSystemMotion(operatingSystem = LINUX, dispatchers = dispatchers).run,
            CommandSystemAccent(operatingSystem = LINUX, dispatchers = dispatchers).run
        )

        val waiting = Executors.newFixedThreadPool(readers.size)

        val readings = readers.map { read ->
            waiting.submit<String?> { read(sleeper) }
        }

        val read = try {
            readings.map { it.get(WAIT_SECONDS, TimeUnit.SECONDS) }
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(
            expected = listOf(null, null),
            actual = read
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
