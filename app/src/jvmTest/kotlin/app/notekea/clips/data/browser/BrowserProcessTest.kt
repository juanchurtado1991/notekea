package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** How a browser is spoken to and ended when it does not do its part: one that never reads, and files still held. */
class BrowserProcessTest {
    private val profiles = Files.createTempDirectory("notekea-profiles")

    // The second look of 2026-12-28: a pipe takes some 64 KB, and a page given back is written whole.
    @Test
    fun `who orders a browser that never reads can still be stopped`() {
        val browser = deaf()
        val devTools = DevTools(browser.orders, browser.replies, {}, {}).apply { start() }

        val isStopped = runBlocking {
            val page = CoroutineScope(Dispatchers.IO).launch { devTools.call("give", "body" to LONG) }
            delay(300.milliseconds)
            withTimeoutOrNull(5.seconds) { page.cancelAndJoin() } != null
        }

        closed(browser)
        assertEquals(true, isStopped)
    }

    @Test
    fun `a browser that never reads is ended, with all that was being written to it`() {
        val browser = deaf()
        DevTools(browser.orders, browser.replies, {}, {}).apply { start() }.tell("give", "body" to LONG)
        Thread.sleep(300)

        assertEquals(true to emptyList(), closed(browser) to profiles.listDirectoryEntries())
    }

    // On Windows a program started at the same moment may hold the other end: a close would wait for its read.
    @Test
    fun `the replies are closed by the one who reads them, once they end`() {
        val closing = CompletableFuture<String>()

        val replies = object : InputStream() {
            override fun read() = -1

            override fun close() {
                closing.complete(Thread.currentThread().name)
            }
        }

        DevTools(OutputStream.nullOutputStream(), replies, {}, {}).start()
        assertEquals("DevTools", runCatching { closing.get(5, TimeUnit.SECONDS) }.getOrNull())
    }

    @Test
    fun `what is ordered goes out whole and in its order, though many order at once`() {
        val written = ByteArrayOutputStream()
        val isOver = CountDownLatch(1)
        val replies = object : InputStream() {
            override fun read(): Int = -1.also { isOver.await() }

            override fun read(bytes: ByteArray, offset: Int, length: Int) = read()
        }
        val devTools = DevTools(written, replies, {}, {}).apply { start() }

        List(8) { thread { repeat(50) { devTools.tell("order") } } }.forEach { it.join() }
        val until = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (written.toString().count { it == END } < 400 && System.nanoTime() < until) Thread.sleep(10)
        isOver.countDown()

        val orders = written.toString().split(END).dropLast(1)
        assertEquals(400 to true, orders.size to orders.all { it.startsWith("{") && it.endsWith("}") })
    }

    // CI on Windows, 2026-12-28: a browser that was ended kept its files a moment more, and its profile stayed.
    @Test
    fun `a profile whose files are let go a moment later is deleted all the same`() {
        val browser = deaf()
        val letGo = held(profiles.listDirectoryEntries().single())
        // Longer than a browser is given to leave.
        val later = thread {
            Thread.sleep(3_000)
            letGo()
        }

        closed(browser)
        later.join()

        assertEquals(emptyList(), profiles.listDirectoryEntries())
    }

    @Test
    fun `what a Notekea that is gone left is not waited for, before a page is read`() {
        val left = profiles.resolve("of-no-one").createDirectories()
        val letGo = held(left)
        val from = System.nanoTime()

        BrowserProcess.sweep(profiles)
        val took = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - from)
        letGo()
        BrowserProcess.sweep(profiles)

        assertEquals(true to emptyList(), (took < 2) to profiles.listDirectoryEntries())
    }

    // A system gives the number of a program that is gone to another: the profile named by it was taken for that one's,
    // and stayed as long as it ran.
    @Test
    fun `a profile is not taken for a later program's that was given its owner's number`() {
        val mine = profiles.resolve("${ProcessHandle.current().pid()}-mine").createDirectories()
        val left = profiles.resolve("left").createDirectories()
        // Linux tells when a program started to the second.
        Thread.sleep(1_500)
        val later = ProcessBuilder(deafProgram().toString()).start()
        Files.move(left, profiles.resolve("${later.pid()}-left"))

        BrowserProcess.sweep(profiles)
        later.destroyForcibly()

        assertEquals(listOf(mine), profiles.listDirectoryEntries())
    }

    // Windows gives a file just opened the number of the pipe just closed: an order would be written in it.
    @Test
    fun `nothing is written to a pipe once it is closed, nor to what was opened in its place`() {
        if (RealBrowser.system != OperatingSystem.WINDOWS) return
        val pipe = WindowsPipe(isToProgram = true)
        val orders = pipe.output()
        pipe.give()
        orders.close()
        val files = List(20) { File.createTempFile("note", ".md") }
        val opened = files.map { it.outputStream() }

        val isRefused = runCatching { orders.write("an order".toByteArray()) }.isFailure
        opened.forEach { it.close() }

        assertEquals(true to "", isRefused to files.joinToString("") { it.readText() })
        files.forEach { it.delete() }
    }

    // A program that takes its pipes and never reads from them.
    private fun deaf(): BrowserProcess =
        BrowserProcess.start(BrowserProgram("Deaf", deafProgram()), emptyList(), RealBrowser.system, profiles)

    private fun deafProgram(): Path {
        val isWindows = RealBrowser.system == OperatingSystem.WINDOWS
        val script = if (isWindows) "@ping -n 60 127.0.0.1 >nul\r\n" else "#!/bin/sh\nexec sleep 60\n"
        val program = Files.writeString(Files.createTempFile("deaf", if (isWindows) ".bat" else ".sh"), script)
        program.toFile().setExecutable(true)
        return program
    }

    // Whether [browser] was closed in the time it has at most, asked from another thread as it may never be.
    private fun closed(browser: BrowserProcess): Boolean = runCatching {
        CompletableFuture.runAsync(browser::close).get(12, TimeUnit.SECONDS)
    }.isSuccess

    // Holds a file of [profile] until what it gives is called: Windows deletes none that is open, and the other
    // systems none of a folder that is read alone.
    private fun held(profile: Path): () -> Unit {
        val folder = profile.resolve("held").createDirectories().toFile()
        val file = folder.resolve("lockfile").apply { writeText("x") }.inputStream()
        folder.setWritable(false)

        return {
            file.close()
            folder.setWritable(true)
        }
    }

    private companion object {
        const val END = '\u0000'
        val LONG = "x".repeat(4 * 1024 * 1024)
    }
}
