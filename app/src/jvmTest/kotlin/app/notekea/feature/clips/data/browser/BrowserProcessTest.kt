package app.notekea.feature.clips.data.browser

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

class BrowserProcessTest {
    private val profiles = Files.createTempDirectory("notekea-profiles")
    private val kept = BrowserProfiles(profiles)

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

    @Test
    fun `a profile whose files are let go a moment later is deleted all the same`() {
        val browser = deaf()
        val letGo = held(profiles.listDirectoryEntries().single())
        val later = thread {
            Thread.sleep(3_000)
            letGo()
        }

        closed(browser)
        later.join()

        assertEquals(emptyList(), profiles.listDirectoryEntries())
    }

    @Test
    fun `a profile still held when its browser closed is deleted by the same Notekea, once it is let go`() {
        val browser = deaf()
        val letGo = held(profiles.listDirectoryEntries().single())
        closed(browser)
        val stayed = profiles.listDirectoryEntries().size

        letGo()
        kept.sweep()

        assertEquals(1 to emptyList(), stayed to profiles.listDirectoryEntries())
    }

    @Test
    fun `what a Notekea that is gone left is not waited for, before a page is read`() {
        val left = profiles.resolve("of-no-one").createDirectories()
        val letGo = held(left)
        val from = System.nanoTime()

        kept.sweep()
        val took = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - from)
        letGo()
        kept.sweep()

        assertEquals(true to emptyList(), (took < 2) to profiles.listDirectoryEntries())
    }

    @Test
    fun `a profile is not taken for a later program's that was given its owner's number`() {
        val mine = profiles.resolve("${ProcessHandle.current().pid()}-mine").createDirectories()
        val left = profiles.resolve("left").createDirectories()
        // Linux tells when a program started only to the second.
        Thread.sleep(1_500)
        val later = ProcessBuilder(deafProgram().toString()).start()
        Files.move(left, profiles.resolve("${later.pid()}-left"))

        kept.sweep()
        later.destroyForcibly()

        assertEquals(listOf(mine), profiles.listDirectoryEntries())
    }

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

    @Test
    fun `a browser is closed with all it started, and its replies end`() {
        val before = ProcessHandle.current().descendants().toList()
        val browser = browserOf(deafProgram("sleep 60 &\ncat <&3"))
        val hasEnded = CompletableFuture<Unit>()
        DevTools(browser.orders, browser.replies, {}, { hasEnded.complete(Unit) }).start()
        val until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        var started = emptyList<ProcessHandle>()

        while (started.size < 2 && System.nanoTime() < until) {
            Thread.sleep(50)
            started = ProcessHandle.current().descendants().toList() - before.toSet()
        }

        closed(browser)
        val left = started.filter { runCatching { it.onExit().get(5, TimeUnit.SECONDS) }.isFailure }
        val isEndKnown = runCatching { hasEnded.get(5, TimeUnit.SECONDS) }.isSuccess
        val names = left.map { it.info().command().orElse("unknown") }
        left.forEach { it.destroyForcibly() }

        assertEquals(
            listOf<Any>(true, emptyList<String>(), true),
            listOf(started.size > 1, names, isEndKnown)
        )
    }

    @Test
    fun `a browser that ended is known to be gone, though what it started holds its replies open`() {
        if (RealBrowser.system == OperatingSystem.WINDOWS) return
        val browser = browserOf(deafProgram("sleep 20 &\nsleep 1\nexit 1"))

        val opened = PageGuard().use { guard ->
            runBlocking { withTimeoutOrNull(10.seconds) { runCatching { RunningBrowser.open(browser, guard) } } }
        }

        closed(browser)
        assertEquals("The browser is gone", opened?.exceptionOrNull()?.message)
    }

    private fun deaf(): BrowserProcess = browserOf(deafProgram())

    private fun browserOf(program: Path): BrowserProcess =
        BrowserProcess.start(BrowserProgram("Deaf", program), emptyList(), RealBrowser.system, kept)

    private fun deafProgram(unix: String = "exec sleep 60"): Path {
        val isWindows = RealBrowser.system == OperatingSystem.WINDOWS
        val script = if (isWindows) "@ping -n 60 127.0.0.1 >nul\r\n" else "#!/bin/sh\n$unix\n"
        val program = Files.writeString(Files.createTempFile("deaf", if (isWindows) ".bat" else ".sh"), script)
        program.toFile().setExecutable(true)
        return program
    }

    private fun closed(browser: BrowserProcess): Boolean = runCatching {
        CompletableFuture.runAsync(browser::close).get(12, TimeUnit.SECONDS)
    }.isSuccess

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
