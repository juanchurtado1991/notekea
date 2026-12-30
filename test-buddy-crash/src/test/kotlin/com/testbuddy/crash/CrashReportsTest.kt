package com.testbuddy.crash

import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrashReportsTest {
    private val folder = Files.createTempDirectory("crash-reports")
    private val config = CrashConfig(
        "Sample",
        "1.2 (m1-rc1)",
        folder.resolve("crashes")
    )
    private val environment = AppEnvironment(
        "Linux 6.8",
        "21.0.5",
        "es-CO",
        "1920×1080 at 125%"
    )

    @AfterTest
    fun tearDown() {
        folder.toFile().deleteRecursively()
    }

    @Test
    fun `a report says the app, when, where, the last steps and the error`() {
        val report = record(IllegalStateException("Layout failed"), listOf("10:15:01 Editor: save shortcut"))

        val lines = report.text.lines()

        assertEquals(
            listOf(
                "Sample crash report",
                "Version: 1.2 (m1-rc1)",
                "Time: 2026-10-26T10:15:30Z",
                "OS: Linux 6.8",
                "Java: 21.0.5",
                "Language: es-CO",
                "Screen: 1920×1080 at 125%",
                "Thread: AWT",
                "",
                "Last steps:",
                "10:15:01 Editor: save shortcut",
                "",
                "java.lang.IllegalStateException"
            ),
            lines.take(13)
        )

        assertEquals(report.text, Files.readString(folder.resolve("crashes/crash-2026-10-26T10-15-30Z.txt")))
    }

    @Test
    fun `no steps say so`() {
        val report = record(IllegalStateException(), emptyList())

        assertTrue("(none recorded)" in report.text.lines())
    }

    @Test
    fun `an error's words stay out, and its causes and places are told`() {
        val lost = NoSuchFileException("/home/ana/Notes/My diagnosis.md")
        val error = IllegalStateException("Ana's note", IllegalArgumentException(lost))
        error.addSuppressed(UnsupportedOperationException("My diagnosis"))

        val report = record(error, emptyList()).text

        assertEquals(emptyList(), listOf("ana", "Ana", "diagnosis").filter { it in report })

        assertEquals(
            listOf(
                "java.lang.IllegalStateException",
                "Suppressed: java.lang.UnsupportedOperationException",
                "Caused by: java.lang.IllegalArgumentException",
                "Caused by: java.nio.file.NoSuchFileException"
            ),
            report.lines().filter { "Exception" in it && "\tat " !in it }.map { it.trim() }
        )

        assertTrue(report.lines().any { it.startsWith("\tat ${CrashReportsTest::class.java.name}.") })
    }

    @Test
    fun `errors that cause each other are told once`() {
        val first = IllegalStateException()
        first.initCause(IllegalArgumentException(first))

        val report = record(first, emptyList()).text

        assertEquals(1, report.lines().count { "IllegalArgumentException" in it })
    }

    @Test
    fun `only the newest reports stay`() {
        repeat(CrashReports.KEPT + 3) { second ->
            record(
                IllegalStateException("crash $second"),
                emptyList(),
                "2026-10-26T10:15:${10 + second}Z"
            )
        }

        val names = Files.list(folder.resolve("crashes")).use { files ->
            files.map { it.fileName.toString() }.sorted().toList()
        }

        assertEquals(CrashReports.KEPT, names.size)
        assertEquals("crash-2026-10-26T10-15-13Z.txt", names.first())
    }

    @Test
    fun `two errors in the same second leave two reports`() {
        record(IllegalStateException(), emptyList())

        record(IllegalArgumentException(), emptyList())

        val crashes = folder.resolve("crashes")

        assertEquals(
            listOf(true, true),
            listOf(
                "IllegalStateException" in Files.readString(crashes.resolve("crash-2026-10-26T10-15-30Z.txt")),
                "IllegalArgumentException" in Files.readString(crashes.resolve("crash-2026-10-26T10-15-30Z-2.txt"))
            )
        )
    }

    @Test
    fun `a report that cannot be written has no path but its text`() {
        Files.writeString(folder.resolve("crashes"), "a file where the folder should be")
        val report = record(IllegalStateException("Layout failed"), emptyList())
        assertEquals(null, report.path)
        assertTrue(report.text.contains("IllegalStateException"))
    }

    @Test
    fun `an old report that cannot be deleted leaves the new one saved, and the others go`() {
        val crashes = folder.resolve("crashes")
        // A folder with something in it cannot be deleted, as a file another program holds on Windows.
        val held = Files.createDirectories(crashes.resolve("crash-2026-01-02.txt")).resolve("held")
        Files.writeString(held, "")
        val older = Files.writeString(crashes.resolve("crash-2026-01-01.txt"), "")

        val reports = List(CrashReports.KEPT) {
            record(IllegalStateException(), emptyList(), "2026-10-26T10:15:${10 + it}Z")
        }

        assertEquals(emptyList(), reports.filter { it.path == null })
        assertEquals(listOf(true, false), listOf(held, older).map(Files::exists))
    }

    private fun record(
        error: Throwable,
        steps: List<String>,
        now: String = "2026-10-26T10:15:30Z"
    ) = CrashReports.record(
        config,
        error,
        "AWT",
        Clock.fixed(Instant.parse(now), ZoneOffset.UTC),
        environment,
        steps
    )
}
