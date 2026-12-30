package app.notekea.core.logging.data

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import java.io.IOException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import kotlin.time.Clock

/** An error's message is left out: it may hold note text, a note's name or the person's folders. */
class FileLogWriter(private val directory: Path, private val clock: Clock) : LogWriter() {
    private val lock = Any()

    override fun isLoggable(tag: String, severity: Severity): Boolean = severity >= Severity.Info

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val error = throwable?.let { ERROR_MARK + typesOf(it) + placeOf(it) }.orEmpty()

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

    private fun typesOf(throwable: Throwable): String = generateSequence(throwable) { it.cause }
        .take(n = MAX_CAUSES)
        .joinToString(CAUSED_BY) { error ->
            val reason = (error as? FileSystemException)?.reason
            listOfNotNull(error::class.simpleName, reason).joinToString(REASON_MARK)
        }

    // Without its words, an error is told apart by where the app met it.
    private fun placeOf(throwable: Throwable): String = throwable
        .stackTrace
        .firstOrNull { it.className.startsWith(APP_PACKAGE) }
        ?.let { "$PLACE_MARK${it.fileName}:${it.lineNumber}" }
        .orEmpty()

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
        private const val APP_PACKAGE = "app.notekea."
        private const val CAUSED_BY = " < "
        private const val ERROR_MARK = " | "
        private const val MAX_CAUSES = 5
        private const val MAX_LINE_LENGTH = 300
        private const val PLACE_MARK = " at "
        private const val REASON_MARK = ": "
    }
}
