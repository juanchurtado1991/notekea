package app.notekea.core.platform.data

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/*
 * Runs desktop helper commands (gio, open, explorer, dbus-send, wl-paste…). [runCommand] discards their output: the
 * exit code, or null when the command does not exist or did not finish in time, is all callers need to choose a
 * fallback. [readCommand] returns what the command printed, and [readCommandText] the same as text.
 */

private const val COMMAND_TIMEOUT_SECONDS = 10L
private const val SUCCESS = 0

// Long enough for an opener that fails to say so.
private const val LAUNCH_SECONDS = 5L

// Runs its arguments beside a `cat` that ends with the pipe the app holds, whatever ended the app, then ends them.
private const val BOUND_SCRIPT = "\"$@\" & trap '' INT TERM HUP; cat > /dev/null; kill $!"
private const val SHELL = "sh"
private const val SHELL_SCRIPT = "-c"

fun runCommand(command: List<String>): Int? = exitCodeOf(command, COMMAND_TIMEOUT_SECONDS) {
    it.destroy()
    null
}

/**
 * [runCommand] for one that opens something for the person (xdg-open…): on some desktops it runs the viewer itself and
 * ends with it, so one still running after a while has opened it and is left alone.
 */
fun launchCommand(command: List<String>): Int? = exitCodeOf(command, LAUNCH_SECONDS) { SUCCESS }

/**
 * [command], for Linux and macOS, ending when the standard input of its process closes: by hand, or by the system when
 * the app ends in any way, killed too. Its process is ended that way and never destroyed.
 */
fun boundToApp(command: List<String>): List<String> = listOf(SHELL, SHELL_SCRIPT, BOUND_SCRIPT, SHELL) + command

private fun exitCodeOf(command: List<String>, seconds: Long, onRunning: (Process) -> Int?): Int? = try {
    val process = ProcessBuilder(command)
        .redirectErrorStream(true)
        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
        .start()

    if (process.waitFor(seconds, TimeUnit.SECONDS)) process.exitValue() else onRunning(process)
} catch (_: IOException) {
    null
}

/**
 * Runs a desktop helper command (wl-paste…) and returns what it printed, or null when the command does not exist,
 * fails, or does not finish in time; its errors are discarded.
 */
fun readCommand(command: List<String>): ByteArray? = try {
    val process = ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start()

    val output = CompletableFuture.supplyAsync {
        process.inputStream.use { it.readBytes() }
    }

    try {
        output.get(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS).takeIf {
            process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS) &&
                process.exitValue() == SUCCESS
        }
    } catch (_: TimeoutException) {
        process.destroy()
        null
    } catch (_: ExecutionException) {
        process.destroy()
        null
    }
} catch (_: IOException) {
    null
}

/** What [command] printed as text, read as [readCommand] reads it, given up after a while like it. */
fun readCommandText(command: List<String>): String? = readCommand(command)?.decodeToString()
