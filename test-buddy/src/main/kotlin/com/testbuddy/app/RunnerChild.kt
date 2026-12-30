package com.testbuddy.app

import com.testbuddy.Suite
import com.testbuddy.SuiteRunner
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.PrintStream
import java.nio.file.Path

internal fun runAutomatedCases(suite: Suite, workFolder: Path, out: PrintStream = eventsOnly()) {
    fun send(event: RunnerEvent) = synchronized(out) {
        // A line of its own even after what a native library left half written there.
        out.print("\n${event.line()}\n")
        out.flush()
    }

    SuiteRunner(suite = suite, workFolder = workFolder).run(
        onStart = { send(RunnerEvent.Started(it.id)) },
        onStep = { send(RunnerEvent.Step(it)) },
        onResult = { send(RunnerEvent.Ended(it)) }
    )

    send(RunnerEvent.Done)
}

/** Keeps the process's output for the events; what the app prints goes with its errors, which are the run's log. */
private fun eventsOnly(): PrintStream {
    System.setOut(System.err)
    return PrintStream(FileOutputStream(FileDescriptor.out), false, Charsets.UTF_8)
}
