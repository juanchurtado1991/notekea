package app.notekea.core.platform.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.platform.domain.OperatingSystem.LINUX
import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.io.path.absolutePathString
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher

class ReadCommandTextTest {
    private val java = ProcessHandle
        .current()
        .info()
        .command()
        .get()

    @Test
    fun `what a tool prints is read, and a tool that never ends is given up`() {
        val printer = listOf(java, programOf("System.out.print(\"<false>\");"))
        val sleeper = listOf(java, programOf("Thread.sleep(600_000);"))
        val printed = readCommandText(printer)

        // Waits on its own thread, so a read that never gives up fails the test instead of hanging it.
        val waiting = Executors.newSingleThreadExecutor()
        val reading = waiting.submit<String?> { readCommandText(sleeper) }

        val stuck = try {
            reading.get(WAIT_SECONDS, TimeUnit.SECONDS)
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(listOf("<false>", null), listOf(printed, stuck))
    }

    @Test
    fun `reduce motion and the accent color give up on a tool that never ends`() {
        val sleeper = listOf(java, programOf("Thread.sleep(600_000);"))
        val dispatchers = FakeAppDispatchers(StandardTestDispatcher())

        val readers = listOf(CommandSystemMotion(LINUX, dispatchers).run, CommandSystemAccent(LINUX, dispatchers).run)

        val waiting = Executors.newFixedThreadPool(readers.size)

        val readings = readers.map { read ->
            waiting.submit<String?> { read(sleeper) }
        }

        val read = try {
            readings.map { it.get(WAIT_SECONDS, TimeUnit.SECONDS) }
        } finally {
            waiting.shutdownNow()
        }

        assertEquals(listOf(null, null), read)
    }

    @Test
    fun `an opener still running has opened and is left alone, and one that fails says so`() {
        val before = ProcessHandle.current().children().toList()
        val opened = launchCommand(listOf(java, programOf("Thread.sleep(600_000);")))
        val viewers = ProcessHandle.current().children().toList() - before.toSet()
        val failed = launchCommand(listOf(java, "--no-such-option"))

        try {
            assertEquals(listOf(0, 1, true, 1), listOf(opened, viewers.size, viewers.all { it.isAlive }, failed))
        } finally {
            viewers.forEach { it.destroyForcibly() }
        }
    }

    @Test
    fun `a command bound to the app ends when the app's end of its pipe closes`() {
        if (File.separatorChar == '\\') return

        val process = ProcessBuilder(boundToApp(listOf(java, programOf("Thread.sleep(600_000);")))).start()
        val shell = process.toHandle()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS)

        while (shell.children().count() < 2 && System.nanoTime() < deadline) Thread.sleep(POLL_MILLIS)

        val children = shell.children().toList()

        try {
            process.outputStream.close()

            children.forEach { it.onExit().get(WAIT_SECONDS, TimeUnit.SECONDS) }

            assertEquals(listOf(2, true), listOf(children.size, process.waitFor(WAIT_SECONDS, TimeUnit.SECONDS)))
        } finally {
            (children + shell).forEach { it.destroyForcibly() }
        }
    }

    private fun programOf(body: String): String {
        val folder = Files.createTempDirectory("notekea-command")
        val source = folder.resolve("Tool.java")

        source.writeText("class Tool { public static void main(String[] a) throws Exception { $body } }")

        return source.absolutePathString()
    }

    private companion object {
        const val POLL_MILLIS = 20L
        const val WAIT_SECONDS = 30L
    }
}
