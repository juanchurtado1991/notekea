package app.notekea.feature.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Duration
import java.util.concurrent.TimeUnit

internal class BrowserProcess private constructor(
    private val process: Process,
    private val profile: BrowserProfile,
    val orders: OutputStream,
    val replies: InputStream,
    private val job: WindowsJob?
) : AutoCloseable {
    @Volatile
    private var isSandboxRefused = false

    // Must be read to its end: a browser whose output nobody takes stops writing and waits.
    private val saying = Thread.ofVirtual().start {
        val words: BufferedReader = if (job == null) process.errorReader() else process.inputReader()

        try {
            words.forEachLine { if (NO_SANDBOX in it) isSandboxRefused = true }
        } catch (_: IOException) {
            // They ended with it.
        }
    }

    fun wasSandboxRefused(): Boolean {
        saying.join(Duration.ofSeconds(LEAVE_SECONDS))
        return isSandboxRefused
    }

    fun onEnd(action: () -> Unit) {
        process.onExit().thenRun(action)
    }

    override fun close() {
        // Taken while it runs: once it ends, what it started is no longer its own.
        val started = startedByIt().toMutableList()

        // Closed on another thread: a browser that stopped reading blocks the write until it is ended.
        Thread.ofPlatform().daemon().start {
            try {
                orders.close()
            } catch (_: IOException) {
                // It left before it was told.
            }
        }

        if (!process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)) {
            started += startedByIt()
            process.destroyForcibly()
        }

        started.forEach { it.destroyForcibly() }
        job?.close()
        process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)

        profile.delete()
    }

    // Once it ended, another program may have its number, and what that one started is not to be touched.
    private fun startedByIt(): List<ProcessHandle> =
        if (process.isAlive) process.descendants().toList() else emptyList()

    companion object {
        private const val LOG_TAG = "BrowserProcess"
        private const val NO_SANDBOX = "No usable sandbox"
        private const val LEAVE_SECONDS = 2L

        // A piped browser takes orders on descriptor 3 and replies on 4; Java only passes the first three.
        private const val PIPED = "exec \"$@\" 3<&0 4>&1 </dev/null >&2"

        private const val PIPES = "--remote-debugging-io-pipes="

        fun start(
            browser: BrowserProgram,
            arguments: List<String>,
            system: OperatingSystem,
            profiles: BrowserProfiles
        ): BrowserProcess {
            val profile = profiles.make()
            val command = listOf(browser.program.toString(), "--user-data-dir=${profile.path}") + arguments

            try {
                return if (system == OperatingSystem.WINDOWS) onWindows(command, profile) else piped(command, profile)
            } catch (exception: IOException) {
                profile.delete()
                throw exception
            }
        }

        private fun piped(command: List<String>, profile: BrowserProfile): BrowserProcess {
            val process = ProcessBuilder(listOf("/bin/sh", "-c", PIPED, LOG_TAG) + command).start()
            return BrowserProcess(process, profile, process.outputStream, process.inputStream, null)
        }

        // Windows passes no more than three pipes by itself, and only a job ends children with Notekea.
        private fun onWindows(command: List<String>, profile: BrowserProfile): BrowserProcess {
            val made = mutableListOf<AutoCloseable>()

            try {
                val orders = WindowsPipe(isToProgram = true).also(made::add)
                val replies = WindowsPipe(isToProgram = false).also(made::add)
                val job = WindowsJob().also(made::add)
                val pipes = "$PIPES${orders.number},${replies.number}"
                val process = ProcessBuilder(command + pipes).redirectErrorStream(true).start()
                made += AutoCloseable(process::destroyForcibly)
                job.take(process.pid())
                orders.give()
                replies.give()
                return BrowserProcess(process, profile, orders.output(), replies.input(), job)
            } catch (exception: IOException) {
                made.forEach { it.close() }
                throw exception
            }
        }
    }
}
