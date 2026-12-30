package app.notekea.core.platform.data

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

private const val COMMAND_TIMEOUT_SECONDS = 10L
private const val SUCCESS = 0

// Long enough for an opener that fails to say so.
private const val LAUNCH_SECONDS = 5L

// Runs the arguments beside a `cat` on the app's pipe, so they end however the app ends.
private const val BOUND_SCRIPT = "\"$@\" & trap '' INT TERM HUP; cat > /dev/null; kill $!"
private const val SHELL = "sh"
private const val SHELL_SCRIPT = "-c"

fun runCommand(command: List<String>): Int? = exitCodeOf(command, COMMAND_TIMEOUT_SECONDS) {
    it.destroy()
    null
}

/** On some desktops the opener runs the viewer itself, so one still running is left alone. */
fun launchCommand(command: List<String>): Int? = exitCodeOf(command, LAUNCH_SECONDS) { SUCCESS }

/** The process ends by closing its stdin and must never be destroyed. */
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

fun readCommandText(command: List<String>): String? = readCommand(command)?.decodeToString()
