package com.testbuddy.app

import java.nio.file.Path
import kotlin.concurrent.thread
import kotlin.io.path.appendText
import kotlin.io.path.writeText

internal class AutomaticRun(
    private val log: Path,
    private val onEvent: (RunnerEvent) -> Unit,
    private val onEnd: (exitCode: Int) -> Unit,
    private val startProcess: (log: Path) -> Process = {
        AppProcess.start(AppProcess.runnerArguments(), log = it)
    }
) {
    private var process: Process? = null

    fun start() {
        log.writeText("")
        val started = startProcess(log)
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
        started.inputStream.bufferedReader().forEachLine { line ->
            val event = RunnerEvent.parse(line)

            when {
                event != null -> onEvent(event)
                line.isNotEmpty() -> log.appendText("$line\n")
            }
        }
    }

    fun stop() {
        process?.descendants()?.forEach { it.destroy() }
        process?.destroy()
    }
}
