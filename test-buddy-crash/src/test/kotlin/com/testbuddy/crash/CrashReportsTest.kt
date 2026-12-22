package com.testbuddy.crash

import java.nio.file.Files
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
        val report = record(
            IllegalStateException("Layout failed"),
            listOf("10:15:01 Editor: save shortcut")
        )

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
                "java.lang.IllegalStateException: Layout failed"
            ),
            lines.take(13)
        )

        assertEquals(
            report.text,
            Files.readString(folder.resolve("crashes/crash-2026-10-26T10-15-30Z.txt"))
        )
    }

    @Test
    fun `long lines are cut and no steps say so`() {
        val report = record(
            IllegalStateException("x".repeat(1_000)),
            emptyList()
        )

        assertTrue("(none recorded)" in report.text.lines())

        assertTrue(
            report.text.lines().all {
                it.length <= CrashReports.MAX_LINE_LENGTH + 1
            }
        )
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

    // The code review of 2026-11-22: the second error of a second replaced the report of the first, the root cause.
    @Test
    fun `two errors in the same second leave two reports`() {
        record(IllegalStateException("The root cause"), emptyList())

        record(IllegalStateException("What followed"), emptyList())

        val crashes = folder.resolve("crashes")

        assertEquals(
            listOf(true, true),
            listOf(
                "The root cause" in Files.readString(crashes.resolve("crash-2026-10-26T10-15-30Z.txt")),
                "What followed" in Files.readString(crashes.resolve("crash-2026-10-26T10-15-30Z-2.txt"))
            )
        )
    }

    @Test
    fun `a report that cannot be written has no path but its text`() {
        Files.writeString(folder.resolve("crashes"), "a file where the folder should be")
        val report = record(IllegalStateException("Layout failed"), emptyList())
        assertEquals(null, report.path)
        assertTrue(report.text.contains("Layout failed"))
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
