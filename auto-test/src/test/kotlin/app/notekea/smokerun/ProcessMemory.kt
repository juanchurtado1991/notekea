package app.notekea.smokerun

import java.io.File
import java.util.concurrent.TimeUnit

internal object ProcessMemory {
    private const val BYTES_PER_MEGABYTE = 1_048_576L
    private const val KILOBYTES_PER_MEGABYTE = 1_024L
    private const val COMMAND_SECONDS = 5L
    private const val LINUX_STATUS = "/proc/self/status"
    private const val LINUX_RESIDENT = "VmRSS:"
    private const val OS_NAME = "os.name"
    private const val MAC = "mac"
    private const val WINDOWS = "windows"
    private val DIGITS = Regex("[^0-9]")

    fun heapUsedMegabytes(): Long {
        System.gc()
        val runtime = Runtime.getRuntime()
        return (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_MEGABYTE
    }

    fun residentMegabytes(): Long? {
        val os = System.getProperty(OS_NAME).lowercase()

        val kilobytes = when {
            os.contains(WINDOWS) -> {
                windowsKilobytes()
            }

            os.contains(MAC) -> {
                commandKilobytes(listOf("ps", "-o", "rss=", "-p", pid()))
            }

            else -> {
                linuxKilobytes()
            }
        }

        return kilobytes?.div(KILOBYTES_PER_MEGABYTE)
    }

    private fun pid(): String = ProcessHandle.current().pid().toString()

    private fun linuxKilobytes(): Long? = File(LINUX_STATUS)
        .takeIf { it.exists() }
        ?.readLines()
        ?.firstOrNull { it.startsWith(LINUX_RESIDENT) }
        ?.replace(regex = DIGITS, replacement = "")
        ?.toLongOrNull()

    private fun windowsKilobytes(): Long? {
        val line = commandOutput(listOf("tasklist", "/FI", "PID eq ${pid()}", "/FO", "CSV", "/NH"))

        return line
            ?.split("\",\"")
            ?.lastOrNull()
            ?.replace(regex = DIGITS, replacement = "")
            ?.toLongOrNull()
    }

    private fun commandKilobytes(command: List<String>): Long? = commandOutput(command)?.trim()?.toLongOrNull()

    private fun commandOutput(command: List<String>): String? = runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        process.waitFor(COMMAND_SECONDS, TimeUnit.SECONDS)
        process.inputStream.bufferedReader().readText()
    }.getOrNull()
}
