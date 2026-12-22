package com.testbuddy.app

import com.testbuddy.CaseResult
import com.testbuddy.sampleSuite
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds

class RunnerEventTest {
    @Test
    fun `every event reads back as it was written, tabs and line breaks included`() {
        val events = listOf(
            RunnerEvent.Started("1.6-03"),
            RunnerEvent.Step("Type “a\tb”"),
            RunnerEvent.Ended(
                CaseResult.Passed("1.6-03", 1_200.milliseconds)
            ),
            RunnerEvent.Ended(CaseResult.Skipped("1.6-04")),
            RunnerEvent.Ended(
                CaseResult.Failed(
                    "1.6-05",
                    "expected \"x\",\nit did not appear",
                    300.milliseconds,
                    Path.of("shots", "1.6-05.png"),
                    listOf("Click “Save”", "Expect “x”")
                )
            ),
            RunnerEvent.Done
        )

        assertEquals(
            events,
            events.map { RunnerEvent.parse(it.line()) }
        )

        assertEquals(null, RunnerEvent.parse("Info: (Vault) loaded 12 notes"))
    }

    // The code review of 2026-11-22: a message quoting a Windows file was cut at its first line by who reads lines.
    @Test
    fun `a message with Windows line breaks stays on one line and reads back whole`() {
        val event = RunnerEvent.Step("expected:\r\nfirst\r\nsecond")

        assertEquals(
            listOf<RunnerEvent?>(event),
            event
                .line()
                .reader()
                .readLines()
                .map { RunnerEvent.parse(it) }
        )
    }

    @Test
    fun `the run in its own process tells each start, step and end, then that it is done`() {
        val suite = sampleSuite {
            automated("1.1-01", "Shows the button") { expectText("Save later") }
            automated("1.1-02", "Shows a ghost") { expectText("Ghost") }
        }

        val out = ByteArrayOutputStream()

        runAutomatedCases(
            suite,
            Files.createTempDirectory("runner"),
            PrintStream(out, true)
        )

        val events = out.toString().lines().mapNotNull { RunnerEvent.parse(it) }

        assertEquals(RunnerEvent.Started("1.1-01"), events.first())
        assertEquals(RunnerEvent.Step("Expect “Save later”"), events[1])
        assertIs<CaseResult.Passed>((events[2] as RunnerEvent.Ended).result)

        assertEquals(
            listOf("Expect “Ghost”"),
            ((events[5] as RunnerEvent.Ended).result as CaseResult.Failed).steps
        )

        assertEquals(RunnerEvent.Done, events.last())
    }
}
