package app.notekea.core.logging.data

import app.notekea.core.common.FakeClock
import co.touchlab.kermit.Severity
import java.nio.file.AccessDeniedException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import kotlin.io.path.readLines
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class FileLogWriterTest {
    private val folder = Files.createTempDirectory("notekea-logs")
    private val writer = FileLogWriter(folder, FakeClock(Instant.parse("2026-12-30T10:00:00Z")))

    @AfterTest
    fun tearDown() {
        folder.toFile().deleteRecursively()
    }

    @Test
    fun `an error is kept by its type and the system's reason, never by its words or its file`() {
        val missing = NoSuchFileException(NOTE)
        val busy = FileSystemException(NOTE, null, "Device or resource busy")

        val errors = listOf(
            missing,
            busy,
            AccessDeniedException(NOTE),
            IllegalStateException("Key \"$NOTE\" was already used", missing),
            java.io.FileNotFoundException("$NOTE (Permission denied)")
        )

        errors.forEach { writer.log(Severity.Warn, "It failed", "Tree", it) }

        assertEquals(
            listOf(
                "NoSuchFileException",
                "FileSystemException: Device or resource busy",
                "AccessDeniedException",
                "IllegalStateException < NoSuchFileException",
                "FileNotFoundException"
            ).map { "2026-12-30T10:00:00Z W Tree: It failed | $it at FileLogWriterTest.kt" },
            folder.resolve("notekea.log").readLines().map { it.substringBeforeLast(':') }
        )
    }

    private companion object {
        const val NOTE = "/home/ana/Notes/My diagnosis.md"
    }
}
