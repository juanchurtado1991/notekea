package com.testbuddy.app

import com.testbuddy.Suite
import com.testbuddy.SuiteRunner
import java.io.PrintStream
import java.nio.file.Path

internal fun runAutomatedCases(suite: Suite, workFolder: Path, out: PrintStream = System.out) {
    fun send(event: RunnerEvent) = synchronized(out) {
        out.println(event.line())
        out.flush()
    }

    SuiteRunner(suite = suite, workFolder = workFolder).run(
        onStart = { send(RunnerEvent.Started(it.id)) },
        onStep = { send(RunnerEvent.Step(it)) },
        onResult = { send(RunnerEvent.Ended(it)) }
    )

    send(RunnerEvent.Done)
}
