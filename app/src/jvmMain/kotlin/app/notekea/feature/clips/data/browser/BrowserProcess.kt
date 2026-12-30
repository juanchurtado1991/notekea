package app.notekea.feature.clips.data.browser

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

    override fun close() {
        // Closed on another thread: a browser that stopped reading blocks the write until it is ended.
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
            logger.w { "A browser's profile stays until the next start: ${exception::class.simpleName}" }
        }
    }

    companion object {
        private const val LOG_TAG = "BrowserProcess"
        private const val NO_SANDBOX = "No usable sandbox"
        private const val LEAVE_SECONDS = 2L
        private const val PID_END = "-"

        // Windows holds the files of an ended program for a few seconds.
        private const val HELD_SECONDS = 5L
        private const val TRY_MILLIS = 50L

        // A piped browser takes orders on descriptor 3 and replies on 4; Java only passes the first three.
        private const val PIPED = "exec \"$@\" 3<&0 4>&1 </dev/null >&2"

        private const val PIPES = "--remote-debugging-io-pipes="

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

        // Windows passes no more than three pipes by itself, and only a job ends children with Notekea.
        private fun onWindows(command: List<String>, profile: Path): BrowserProcess {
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

        @OptIn(ExperimentalPathApi::class)
        fun sweep(profiles: Path) {
            profiles.toFile().listFiles().orEmpty().forEach { folder ->
                runCatching { if (!isOwned(folder.toPath())) folder.toPath().deleteRecursively() }
            }
        }

        // A process number is reused, so one started after the profile is not its owner; unknown start counts as owner.
        private fun isOwned(profile: Path): Boolean {
            val number = profile.name.substringBefore(PID_END).toLongOrNull() ?: return false
            val owner = ProcessHandle.of(number).orElse(null) ?: return false
            val started = owner.info().startInstant().orElse(null) ?: return true
            val made = Files.readAttributes(profile, BasicFileAttributes::class.java).creationTime()
            return !started.isAfter(made.toInstant())
        }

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
