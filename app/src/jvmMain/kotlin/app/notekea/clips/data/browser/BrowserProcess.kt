package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import co.touchlab.kermit.Logger
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.name

/**
 * A browser started for reading pages, with an empty [profile] of its own that goes with it. It takes its [orders] and
 * gives its [replies] by two pipes only Notekea holds, never a port of the computer, and ends when they close: Notekea
 * closed them, or is gone. On Windows a [WindowsJob] ends too whatever it started.
 */
internal class BrowserProcess private constructor(
    private val process: Process,
    private val profile: Path,
    val orders: OutputStream,
    val replies: InputStream,
    private val job: WindowsJob?
) : AutoCloseable {
    private val logger = Logger.withTag(LOG_TAG)

    @Volatile
    private var isSandboxRefused = false

    // Read to its end: a browser whose words nobody takes stops writing, and waits.
    private val saying = Thread.ofVirtual().start {
        val words: BufferedReader = if (job == null) process.errorReader() else process.inputReader()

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

    /**
     * Ends the browser, giving it a moment to leave on its own, and deletes its profile. Its [replies] are left to who
     * reads them, as they end with it.
     */
    override fun close() {
        // Not waited for: one that stopped reading holds what is being written to it, until it is ended.
        Thread.ofPlatform().daemon().start {
            try {
                orders.close()
            } catch (_: IOException) {
                // It left before it was told.
            }
        }

        if (!process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)) process.destroyForcibly()
        job?.close()
        process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)

        try {
            delete(profile)
        } catch (exception: IOException) {
            // The next start deletes it.
            logger.w { "A browser's profile stays until the next start: ${exception::class.simpleName}" }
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

        // What Windows is told the pipes by: the numbers of their ends.
        private const val PIPES = "--remote-debugging-io-pipes="

        /** Starts [browser] on [system] with [arguments] and a new profile in [profiles]. */
        @OptIn(ExperimentalPathApi::class)
        fun start(
            browser: BrowserProgram,
            arguments: List<String>,
            system: OperatingSystem,
            profiles: Path
        ): BrowserProcess {
            Files.createDirectories(profiles)
            val profile = Files.createTempDirectory(profiles, "${ProcessHandle.current().pid()}$PID_END")
            val command = listOf(browser.program.toString(), "--user-data-dir=$profile") + arguments

            try {
                return if (system == OperatingSystem.WINDOWS) onWindows(command, profile) else piped(command, profile)
            } catch (exception: IOException) {
                profile.deleteRecursively()
                throw exception
            }
        }

        private fun piped(command: List<String>, profile: Path): BrowserProcess {
            val process = ProcessBuilder(listOf("/bin/sh", "-c", PIPED, LOG_TAG) + command).start()
            return BrowserProcess(process, profile, process.outputStream, process.inputStream, null)
        }

        // Windows gives a program no more than three pipes by itself, and ends with Notekea only what is in a job.
        private fun onWindows(command: List<String>, profile: Path): BrowserProcess {
            val made = mutableListOf<AutoCloseable>()

            try {
                val orders = WindowsPipe(isToProgram = true).also(made::add)
                val replies = WindowsPipe(isToProgram = false).also(made::add)
                val job = WindowsJob().also(made::add)
                val pipes = "$PIPES${orders.number},${replies.number}"
                val process = ProcessBuilder(command + pipes).redirectErrorStream(true).start()
                // One that cannot be tied to Notekea is not left running.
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

        /** Deletes the profiles in [profiles] of a Notekea that is gone without closing its browser, those it can. */
        @OptIn(ExperimentalPathApi::class)
        fun sweep(profiles: Path) {
            profiles.toFile().listFiles().orEmpty().forEach { folder ->
                runCatching { if (!isOwned(folder.toPath())) folder.toPath().deleteRecursively() }
            }
        }

        // Whether the Notekea that made [profile] still runs. Its number is given to another program once it is gone:
        // that one started after the profile was made. One the system does not tell the start of is taken as the owner:
        // a profile is better left than taken from a browser that reads.
        private fun isOwned(profile: Path): Boolean {
            val number = profile.name.substringBefore(PID_END).toLongOrNull() ?: return false
            val owner = ProcessHandle.of(number).orElse(null) ?: return false
            val started = owner.info().startInstant().orElse(null) ?: return true
            val made = Files.readAttributes(profile, BasicFileAttributes::class.java).creationTime()
            return !started.isAfter(made.toInstant())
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
