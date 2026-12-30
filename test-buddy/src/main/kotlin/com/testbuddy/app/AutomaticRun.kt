package com.testbuddy.app

import java.nio.file.Path
import kotlin.concurrent.thread

internal class AutomaticRun(
    private val log: Path,
    private val onEvent: (RunnerEvent) -> Unit,
    private val onEnd: (exitCode: Int) -> Unit,
    private val startProcess: () -> Process = {
        AppProcess.start(AppProcess.runnerArguments())
    }
) {
    private var process: Process? = null

    fun start() {
        val started = startProcess()
        process = started

        thread(isDaemon = true, name = "test-buddy-run") {
            // If an event breaks the manager, the run is stopped and still told as ended, or it stays on "running".
            try {
                read(started)
            } catch (failure: Throwable) {
                stop()
                throw failure
            } finally {
                onEnd(started.waitFor())
            }
        }
    }

    private fun read(started: Process) {
        log.toFile().bufferedWriter().use { writer ->
            started.inputStream.bufferedReader().forEachLine { line ->
                val event = RunnerEvent.parse(line)
                if (event == null) writer.appendLine(line) else onEvent(event)
            }
        }
    }

    fun stop() {
        process?.descendants()?.forEach { it.destroy() }
        process?.destroy()
    }
}
