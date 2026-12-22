package com.testbuddy

import com.testbuddy.crash.AppEnvironment
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class FormatReportTest {
    private val suite = sampleSuite {
        automated("1.6-03", "Opening a note from the quick switcher") {}

        automated("1.6-04", "Searching content") {}

        manual("1.17-02", ManualReason.EYES) {
            title("Dark mode follows the system")
            steps("Switch")
            expected("Dark")
        }
    }
    private val environment = AppEnvironment(
        "Windows 11 10.0",
        "21.0.5",
        "es-CO",
        "1920×1080 at 125%"
    )

    @Test
    fun `a report lists the machine, the counts and every failure in English`() {
        val report = formatReport(
            suite,
            environment,
            listOf(
                CaseResult.Failed(
                    "1.6-03",
                    "expected to see \"Lisbon trip\", it did not appear",
                    2.minutes,
                    Path.of("shots", "1.6-03.png"),
                    listOf("Press Mod+P", "Type “lisbon”")
                ),
                CaseResult.Passed("1.6-04", 15.minutes),
                CaseResult.Skipped("1.6-05")
            ),
            listOf(
                ManualAnswer.Failed(
                    "1.17-02",
                    "the sidebar stayed white",
                    "1.17-02.png",
                    listOf("10:15:01 Workspace: OnSidePanelToggle")
                ),
                ManualAnswer.Passed("1.17-03"),
                ManualAnswer.NotRun("1.17-04")
            ),
            "last log line\n"
        )

        assertEquals(EXPECTED_REPORT, report)
    }

    @Test
    fun `a short run counts seconds, and no diagnostics leaves the section out`() {
        val report = formatReport(
            suite,
            environment,
            listOf(
                CaseResult.Passed("1.6-04", 42.seconds)
            ),
            emptyList()
        )

        assertTrue(report.contains("Automatic: 1 passed, 0 failed, 0 skipped (42 s)"))
        assertTrue(!report.contains("Diagnostics"))
    }

    @Test
    fun `the current machine is described`() {
        val current = AppEnvironment.current()

        assertTrue(
            current.system.isNotBlank() &&
                current.language.isNotBlank() &&
                current.screen.isNotBlank()
        )
    }

    @Test
    fun `the cases skipped for a missing precondition are named with what they need`() {
        val needy = sampleSuite {
            automated(
                "3.3-02",
                "Answers",
                precondition = Precondition("a chat model") { false }
            ) {}
        }

        val report = formatReport(
            needy,
            environment,
            listOf(CaseResult.Skipped("3.3-02")),
            emptyList()
        )

        assertTrue(report.contains("  Skipped, they need a chat model: 3.3-02"))
    }

    private companion object {
        val EXPECTED_REPORT =
            """
            Sample QA report
            Sample 1.0
            OS: Windows 11 10.0
            Java: 21.0.5
            Language: es-CO
            Screen: 1920×1080 at 125%
            Automatic: 1 passed, 1 failed, 1 skipped (17 min)
              ❌ 1.6-03 Opening a note from the quick switcher: expected to see "Lisbon trip", it did not appear (screenshot: 1.6-03.png)
                 Last steps of the test:
                   Press Mod+P
                   Type “lisbon”
            Manual: 1 passed, 1 failed, 1 not run
              ❌ 1.17-02 Dark mode follows the system: "the sidebar stayed white" (screenshot: 1.17-02.png)
                 Last steps in Sample:
                   10:15:01 Workspace: OnSidePanelToggle
              Not run: 1.17-04
            Diagnostics:
            last log line
            """.trimIndent() + "\n"
    }
}
