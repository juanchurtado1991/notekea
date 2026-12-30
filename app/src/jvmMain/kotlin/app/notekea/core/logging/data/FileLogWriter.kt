package app.notekea.core.logging.data

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import kotlin.time.Clock

/** Lines are cut because an error's message could hold note text. */
class FileLogWriter(private val directory: Path, private val clock: Clock) : LogWriter() {
    private val lock = Any()

    override fun isLoggable(tag: String, severity: Severity): Boolean = severity >= Severity.Info

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val error = throwable
            ?.let {
                " | ${it::class.simpleName}: ${it.message.orEmpty()}"
            }.orEmpty()

        val line = "${clock.now()} ${severity.name.first()} $tag: $message$error".take(n = MAX_LINE_LENGTH) +
            "\n"

        synchronized(lock) {
            try {
                Files.createDirectories(directory)
                val current = directory.resolve(LogFiles.name(0))

                val isFull = Files.exists(current) && Files.size(current) + line.length > LogFiles.MAX_BYTES

                if (isFull) rotate()

                Files.writeString(
                    current,
                    line,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
                )
            } catch (_: IOException) {
                // Logging never fails the app: a full disk or locked file only loses this line.
            }
        }
    }

    private fun rotate() {
        Files.deleteIfExists(directory.resolve(LogFiles.name(LogFiles.KEPT - 1)))

        (LogFiles.KEPT - 2 downTo 0).forEach { index ->
            val file = directory.resolve(LogFiles.name(index))

            if (Files.exists(file)) {
                Files.move(
                    file,
                    directory.resolve(LogFiles.name(index + 1)),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }
        }
    }

    companion object {
        const val MAX_LINE_LENGTH = 300
    }
}
