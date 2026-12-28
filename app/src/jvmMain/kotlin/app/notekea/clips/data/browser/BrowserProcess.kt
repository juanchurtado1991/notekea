package app.notekea.clips.data.browser

import app.notekea.core.platform.domain.OperatingSystem
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.time.Duration.Companion.seconds

/**
 * A browser started for reading pages, with an empty [profile] of its own that goes with it. It cannot outlive Notekea:
 * on Windows it is in a [WindowsJob], elsewhere a small shell ends it when the pipe Notekea holds closes.
 */
internal class BrowserProcess private constructor(
    private val process: Process,
    private val profile: Path,
    private val job: WindowsJob?
) : AutoCloseable {
    private val logger = Logger.withTag(LOG_TAG)
    private val listening = CompletableDeferred<String?>()

    /** Whether the system did not let the browser close its pages in a sandbox, without which it does not start. */
    @Volatile
    var isSandboxRefused = false
        private set

    init {
        // Read to its end: a browser whose output nobody takes stops writing, and waits.
        Thread.ofVirtual().start {
            try {
                process.inputReader().forEachLine(::read)
            } catch (_: IOException) {
                // Its output ended with it.
            }

            listening.complete(null)
        }
    }

    private fun read(line: String) {
        if (NO_SANDBOX in line) isSandboxRefused = true
        if (line.startsWith(LISTENING)) listening.complete(line.removePrefix(LISTENING).trim())
    }

    /** The address the browser takes orders at, or null when it ended, or did not say it in time. */
    suspend fun address(): String? = withTimeoutOrNull(START_LIMIT) { listening.await() }

    /** Ends the browser, giving it a moment to leave on its own if it was asked to, and deletes its profile. */
    @OptIn(ExperimentalPathApi::class)
    override fun close() {
        process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)
        job?.close()
        process.outputStream.close()
        process.waitFor(LEAVE_SECONDS, TimeUnit.SECONDS)

        try {
            profile.deleteRecursively()
        } catch (exception: IOException) {
            // A file a process of it still holds: the next start deletes it.
            logger.w { "A browser's profile stays until the next start: ${exception::class.simpleName}" }
        }
    }

    companion object {
        private const val LOG_TAG = "BrowserProcess"
        private const val LISTENING = "DevTools listening on "
        private const val NO_SANDBOX = "No usable sandbox"
        private val START_LIMIT = 30.seconds
        private const val LEAVE_SECONDS = 2L
        private const val PID_END = "-"

        // The browser is its child, so its number is not another program's while it waits for it. `read` ends when the
        // pipe closes: Notekea closed it, or is gone.
        private val WATCHED =
            """
            trap '' INT HUP TERM
            exec 3<&0
            "$@" </dev/null 3<&- &
            browser=$!
            { read -r _; kill -9 "${'$'}browser"; } <&3 &
            watcher=$!
            exec 3<&-
            wait "${'$'}browser"
            kill -9 "${'$'}watcher"
            """.trimIndent()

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
            val isWindows = system == OperatingSystem.WINDOWS
            val started = if (isWindows) command else listOf("/bin/sh", "-c", WATCHED, LOG_TAG) + command
            val process = ProcessBuilder(started).redirectErrorStream(true).start()

            val job = if (isWindows) tied(process) else null
            return BrowserProcess(process, profile, job)
        }

        // One that cannot be tied to Notekea is not left running.
        private fun tied(process: Process): WindowsJob = try {
            WindowsJob().also { it.take(process.pid()) }
        } catch (exception: IOException) {
            process.destroyForcibly()
            throw exception
        }

        /** Deletes the profiles in [profiles] of a Notekea that is gone without closing its browser. */
        @OptIn(ExperimentalPathApi::class)
        fun sweep(profiles: Path) {
            val left = profiles.toFile().listFiles().orEmpty().filter { folder ->
                val owner = folder.name.substringBefore(PID_END).toLongOrNull()
                owner == null || ProcessHandle.of(owner).isEmpty
            }

            left.forEach { runCatching { it.toPath().deleteRecursively() } }
        }
    }
}
