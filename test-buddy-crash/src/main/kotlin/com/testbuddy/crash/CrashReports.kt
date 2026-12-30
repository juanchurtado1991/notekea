package com.testbuddy.crash

import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Clock
import java.time.temporal.ChronoUnit

/** An error message could carry the person's text, so lines and report length are cut. */
public object CrashReports {
    public const val KEPT: Int = 10
    public const val MAX_LINE_LENGTH: Int = 300
    public const val MAX_LINES: Int = 400

    public fun record(
        config: CrashConfig,
        error: Throwable,
        threadName: String,
        clock: Clock = Clock.systemUTC(),
        environment: AppEnvironment = AppEnvironment.current(),
        steps: List<String> = Breadcrumbs.recent()
    ): CrashReport {
        val time = clock.instant().truncatedTo(ChronoUnit.SECONDS).toString()

        val text = text(config, error, threadName, time, environment, steps)

        val path = try {
            save(
                config.reportFolder,
                "crash-${time.replace(':', '-')}",
                text
            )
        } catch (_: IOException) {
            null
        }

        return CrashReport(text, path)
    }

    private fun text(
        config: CrashConfig,
        error: Throwable,
        threadName: String,
        time: String,
        environment: AppEnvironment,
        steps: List<String>
    ): String {
        val header = listOf("${config.appName} crash report", "Version: ${config.version}", "Time: $time") +
            environment.lines() + "Thread: $threadName"

        val lastSteps = listOf("", "Last steps:") + steps.ifEmpty { listOf("(none recorded)") }

        val trace = listOf("") + error.stackTraceToString().lines().filter { it.isNotBlank() }

        return (header + lastSteps + trace)
            .take(n = MAX_LINES)
            .joinToString("\n", postfix = "\n") {
                if (it.length > MAX_LINE_LENGTH) {
                    it.take(MAX_LINE_LENGTH) + "…"
                } else {
                    it
                }
            }
    }

    // Two errors in one second share a name, so a report only goes to a new file, never replacing the first.
    private fun save(folder: Path, stem: String, text: String): String {
        Files.createDirectories(folder)

        val file = generateSequence(seed = 1) {
            it + 1
        }.map { folder.resolve(if (it == 1) "$stem.txt" else "$stem-$it.txt") }
            .first { isCreated(it, text) }

        Files.list(folder).use { files ->
            files
                .filter { it.fileName.toString().startsWith("crash-") }
                .sorted(Comparator.reverseOrder())
                .skip(KEPT.toLong())
                .forEach { Files.deleteIfExists(it) }
        }

        return file.toString()
    }

    private fun isCreated(file: Path, text: String): Boolean = try {
        Files.writeString(file, text, StandardOpenOption.CREATE_NEW)
        true
    } catch (_: FileAlreadyExistsException) {
        false
    }
}
