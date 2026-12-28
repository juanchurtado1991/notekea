package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import co.touchlab.kermit.Logger
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively

/**
 * A browser started for reading pages, with an empty [profile] of its own that goes with it. It takes its [orders] and
 * gives its [replies] by two pipes only Notekea holds, never a port of the computer, and ends when they close: Notekea
 * closed them, or is gone. On Windows a [WindowsJob] ends too whatever it started.
 */
internal class BrowserProcess private constructor(
    private val process: Process,
    private val profile: Path,
    private val windows: Windows?
) : AutoCloseable {
    private val logger = Logger.withTag(LOG_TAG)

    val orders: OutputStream = windows?.orders?.output() ?: process.outputStream
    val replies: InputStream = windows?.replies?.input() ?: process.inputStream

    @Volatile
    private var isSandboxRefused = false

    // Read to its end: a browser whose words nobody takes stops writing, and waits.
    private val saying = Thread.ofVirtual().start {
        val words: BufferedReader = if (windows == null) process.errorReader() else process.inputReader()

        try {
            words.forEachLine { if (NO_SANDBOX in it) isSandboxRefused = true }
        } catch (_: IOException) {
            // They ended with it.
        }
    }

    /**
     * Whether the system did not let the browser close its pages in a sandbox, without which it does not start; asked
     * once it is closed, as it is the last thing it says.
     */
    fun wasSandboxRefused(): Boolean {
        saying.join(Duration.ofSeconds(LEAVE_SECONDS))
        return isSandboxRefused
    }

    /** Ends the browser, giving it a moment to leave on its own, and deletes its profile. */
    override fun close() {
        try {
            orders.close()
        } catch (_: IOException) {
            // It left before it was told.
        }

        if (!process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)) process.destroyForcibly()
        windows?.close()
        process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)

        try {
            delete(profile)
        } catch (exception: IOException) {
            // The next start deletes it.
            logger.w { "A browser's profile stays until the next start: ${exception::class.simpleName}" }
        }
    }

    /** What Windows does not do as the other systems: the two pipes are made apart, and what ends with it is told. */
    private class Windows : AutoCloseable {
        val orders = WindowsPipe(isToProgram = true)
        val replies = WindowsPipe(isToProgram = false)
        private val job = WindowsJob()

        /** What the browser is told its pipes by. */
        val argument: String get() = "--remote-debugging-io-pipes=${orders.number},${replies.number}"

        fun start(command: List<String>): Process {
            val process = ProcessBuilder(command + argument).redirectErrorStream(true).start()

            try {
                job.take(process.pid())
            } catch (exception: IOException) {
                // One that cannot be tied to Notekea is not left running.
                process.destroyForcibly()
                throw exception
            }

            orders.give()
            replies.give()
            return process
        }

        override fun close() {
            job.close()
            orders.close()
            replies.close()
        }
    }

    companion object {
        private const val LOG_TAG = "BrowserProcess"
        private const val NO_SANDBOX = "No usable sandbox"
        private const val LEAVE_SECONDS = 2L
        private const val PID_END = "-"

        // Windows still holds the files of a program that was ended, 2.8 seconds at most in what was measured.
        private const val HELD_SECONDS = 5L
        private const val TRY_MILLIS = 50L

        // A browser takes its orders by its descriptor 3 and replies by its 4; Java gives a program its first three.
        private const val PIPED = "exec \"$@\" 3<&0 4>&1 </dev/null >&2"

        /** Starts [browser] on [system] with [arguments] and a new profile in [profiles]. */
        fun start(
            browser: BrowserProgram,
            arguments: List<String>,
            system: OperatingSystem,
            profiles: Path
        ): BrowserProcess {
            Files.createDirectories(profiles)
            val profile = Files.createTempDirectory(profiles, "${ProcessHandle.current().pid()}$PID_END")
            val command = listOf(browser.program.toString(), "--user-data-dir=$profile") + arguments
            var windows: Windows? = null

            try {
                windows = if (system == OperatingSystem.WINDOWS) Windows() else null
                val process = windows?.start(command) ?: startPiped(command)
                return BrowserProcess(process, profile, windows)
            } catch (exception: IOException) {
                windows?.close()
                delete(profile)
                throw exception
            }
        }

        private fun startPiped(command: List<String>): Process =
            ProcessBuilder(listOf("/bin/sh", "-c", PIPED, LOG_TAG) + command).start()

        /** Deletes the profiles in [profiles] of a Notekea that is gone without closing its browser. */
        fun sweep(profiles: Path) {
            val left = profiles.toFile().listFiles().orEmpty().filter { folder ->
                val owner = folder.name.substringBefore(PID_END).toLongOrNull()
                owner == null || ProcessHandle.of(owner).isEmpty
            }

            left.forEach { runCatching { delete(it.toPath()) } }
        }

        /** Deletes [profile], waiting for the files the system still holds of a browser that ended. */
        @OptIn(ExperimentalPathApi::class)
        private fun delete(profile: Path) {
            val until = System.nanoTime() + TimeUnit.SECONDS.toNanos(HELD_SECONDS)

            while (true) {
                try {
                    return profile.deleteRecursively()
                } catch (exception: IOException) {
                    if (System.nanoTime() > until) throw exception
                    Thread.sleep(TRY_MILLIS)
                }
            }
        }
    }
}
