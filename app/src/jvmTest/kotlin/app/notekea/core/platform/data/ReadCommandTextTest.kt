package app.notekea.core.platform.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.platform.domain.OperatingSystem.LINUX
import kotlinx.coroutines.test.StandardTestDispatcher
import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.io.path.absolutePathString
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** A system tool's answer, read as the appearance settings read it, on real processes of the running Java. */
class ReadCommandTextTest {
    private val java = ProcessHandle
        .current()
        .info()
        .command()
        .get()

    // The code review of 2026-12-20: a `gsettings` that never answered blocked an IO thread forever.
    @Test
    fun `what a tool prints is read, and a tool that never ends is given up`() {
        val printer = listOf(java, programOf("System.out.print(\"<false>\");"))
        val sleeper = listOf(java, programOf("Thread.sleep(600_000);"))
        val printed = readCommandText(printer)

        // Waited for on a thread of its own, as an IO thread runs it, so a read that never gives up fails the test
        // instead of hanging it.
        val waiting = Executors.newSingleThreadExecutor()
        val reading = waiting.submit<String?> { readCommandText(sleeper) }

        val stuck = try {
            reading.get(WAIT_SECONDS, TimeUnit.SECONDS)
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(
            listOf("<false>", null),
            listOf(printed, stuck)
        )
    }

    // The audit of 2026-12-21: the test above passed with either setting's default reader put back to one with no
    // timeout. Each reads through its own default here, so a default that never gives up fails it.
    @Test
    fun `reduce motion and the accent color give up on a tool that never ends`() {
        val sleeper = listOf(java, programOf("Thread.sleep(600_000);"))
        val dispatchers = FakeAppDispatchers(StandardTestDispatcher())

        val readers = listOf(
            CommandSystemMotion(LINUX, dispatchers).run,
            CommandSystemAccent(LINUX, dispatchers).run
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
            listOf(null, null),
            read
        )
    }

    // `xdg-open` runs the viewer itself on a desktop it does not know: the viewer was closed after ten seconds and the
    // file reported as not opened.
    @Test
    fun `an opener still running has opened and is left alone, and one that fails says so`() {
        val before = ProcessHandle.current().children().toList()
        val opened = launchCommand(listOf(java, programOf("Thread.sleep(600_000);")))
        val viewers = ProcessHandle.current().children().toList() - before.toSet()
        val failed = launchCommand(listOf(java, "--no-such-option"))

        try {
            assertEquals(
                listOf(0, 1, true, 1),
                listOf(opened, viewers.size, viewers.all { it.isAlive }, failed)
            )
        } finally {
            viewers.forEach { it.destroyForcibly() }
        }
    }

    // `gdbus monitor` ran for hours after an app that ended without closing it. Closing the pipe is what the system
    // does when the app is killed.
    @Test
    fun `a command bound to the app ends when the app's end of its pipe closes`() {
        if (File.separatorChar == '\\') return

        val process = ProcessBuilder(boundToApp(listOf(java, programOf("Thread.sleep(600_000);")))).start()
        val shell = process.toHandle()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS)

        // The shell's own two: the command and what waits for the pipe.
        while (shell.children().count() < 2 && System.nanoTime() < deadline) Thread.sleep(POLL_MILLIS)

        val children = shell.children().toList()

        try {
            process.outputStream.close()

            children.forEach { it.onExit().get(WAIT_SECONDS, TimeUnit.SECONDS) }

            assertEquals(
                listOf(2, true),
                listOf(children.size, process.waitFor(WAIT_SECONDS, TimeUnit.SECONDS))
            )
        } finally {
            (children + shell).forEach { it.destroyForcibly() }
        }
    }

    // A one-file Java program, which `java` runs from its source.
    private fun programOf(body: String): String {
        val folder = Files.createTempDirectory("notekea-command")
        val source = folder.resolve("Tool.java")

        source.writeText(
            "class Tool { public static void main(String[] a) throws Exception { $body } }"
        )

        return source.absolutePathString()
    }

    private companion object {
        const val POLL_MILLIS = 20L
        const val WAIT_SECONDS = 30L
    }
}
