package com.testbuddy.app

import com.testbuddy.CaseResult
import com.testbuddy.ManualAnswer
import com.testbuddy.Suite
import com.testbuddy.crash.AppEnvironment
import com.testbuddy.crash.Breadcrumbs
import com.testbuddy.formatReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.extension
import kotlin.time.Duration

/**
 * The manager's work for one [suite]: runs the automatic cases in their own process ([startRun]), walks the tester
 * through the manual ones a step at a time, preparing each case's data, and writes the report. What the tester did is
 * kept in [folders], so the app can close or restart and the manager goes on where it was.
 */
internal class ManagerSession(
    private val suite: Suite,
    private val folders: AutoTestFolders,
    private val environment: () -> AppEnvironment = AppEnvironment::current,
    private val startRun: (
        onEvent: (RunnerEvent) -> Unit,
        onEnd: (Int) -> Unit
    ) -> AutomaticRun = { onEvent, onEnd ->
        AutomaticRun(
            log = folders.report.resolve(RUN_LOG),
            onEvent = onEvent,
            onEnd = onEnd
        ).also { it.start() }
    }
) {
    private val resultStore = resultStore(folders.work.resolve(RESULTS))
    private val answerStore = answerStore(folders.work.resolve(ANSWERS))
    private val position = PositionStore(folders.work.resolve(POSITION))
    private val manualData = ManualData(suite.dataSources, folders.data)
    private val mutableState = MutableStateFlow(restoredState())
    private var run: AutomaticRun? = null

    // Written by the tester's clicks and read on the run's own thread when it ends.
    @Volatile private var isStopping = false

    @Volatile private var sawDone = false

    val state: StateFlow<ManagerState> = mutableState.asStateFlow()

    fun startAutomatic() {
        if (mutableState.value.isRunning) return
        isStopping = false
        sawDone = false

        mutableState.update {
            it.copy(
                results = emptyMap(),
                isRunning = true,
                runningId = null,
                startedAt = System.currentTimeMillis()
            )
        }

        run = startRun(::onEvent, ::onEnd)
    }

    fun stopAutomatic() {
        isStopping = true
        run?.stop()
    }

    fun select(tab: ManagerTab) {
        if (tab == ManagerTab.REPORT) writeReport()

        if (tab == ManagerTab.MANUAL) {
            showManual(mutableState.value.manualIndex, mutableState.value.manualStep)
        }

        mutableState.update { it.copy(tab) }

        savePosition()
    }

    fun nextStep() = moveStep(1)

    fun previousStep() = moveStep(-1)

    fun pass() = answer(ManualAnswer.Passed(currentManual().id))

    fun fail(note: String, screenshot: Path?) {
        val id = currentManual().id

        val name = screenshot?.let { copyIntoReport(it, "$id.${it.extension}") }

        answer(
            ManualAnswer.Failed(
                id,
                note.trim(),
                name,
                Breadcrumbs.recent()
            )
        )
    }

    fun skip() = showManual(
        mutableState.value.manualIndex + 1,
        0
    )

    fun previousCase() = showManual(
        mutableState.value.manualIndex - 1,
        0
    )

    /** The current case's own variables for a restart (a crash test), none for the others. */
    fun launchEnvironment(): Map<String, String> = suite
        .manual
        .getOrNull(mutableState.value.manualIndex)
        ?.launchEnvironment
        .orEmpty()

    private fun onEvent(event: RunnerEvent) {
        when (event) {
            is RunnerEvent.Started -> {
                mutableState.update { it.copy(runningId = event.id, runningSteps = emptyList()) }
            }

            is RunnerEvent.Step -> {
                mutableState.update {
                    it.copy(runningSteps = (it.runningSteps + event.text).takeLast(SHOWN_STEPS))
                }
            }

            is RunnerEvent.Ended -> {
                mutableState.update {
                    it.copy(
                        results =
                            it.results + (event.result.id to event.result)
                    )
                }

                resultStore.save(mutableState.value.results.values)
            }

            RunnerEvent.Done -> {
                sawDone = true
            }
        }
    }

    /** A run that ends without its [RunnerEvent.Done] or with an error died, unless the tester stopped it. */
    private fun onEnd(exitCode: Int) {
        val hasDied = !isStopping && (!sawDone || exitCode != 0)
        if (hasDied) failStoppedCase(exitCode)
        mutableState.update { it.copy(isRunning = false, runningId = null) }
    }

    /** The case the dead process was in, or the next one when it died between two: the rest are left skipped. */
    private fun failStoppedCase(exitCode: Int) {
        val current = mutableState.value

        val id = current.runningId?.takeUnless {
            it in current.results
        }
            ?: suite
                .automated
                .firstOrNull {
                    it.id !in current.results
                }?.id
            ?: return

        val failed = CaseResult.Failed(
            id,
            "the test process stopped (exit code $exitCode)",
            Duration.ZERO,
            steps = current.runningSteps
        )

        mutableState.update { it.copy(results = it.results + (id to failed)) }

        resultStore.save(mutableState.value.results.values)
    }

    private fun moveStep(by: Int) {
        val steps = currentManual().stepList.size

        mutableState.update {
            it.copy(
                manualStep = (it.manualStep + by).coerceIn(0, steps)
            )
        }

        savePosition()
    }

    private fun answer(answer: ManualAnswer) {
        mutableState.update { it.copy(answers = it.answers + (answer.id to answer)) }

        answerStore.save(mutableState.value.answers.values)
        val next = mutableState.value.manualIndex + 1

        if (next < suite.manual.size) {
            showManual(next, 0)
        } else {
            select(ManagerTab.REPORT)
        }
    }

    private fun showManual(index: Int, step: Int) {
        val case = suite.manual.getOrNull(index) ?: return
        manualData.prepare(case.data)
        mutableState.update { it.copy(manualIndex = index, manualStep = step) }
        savePosition()
    }

    private fun currentManual() = suite.manual[mutableState.value.manualIndex]

    private fun writeReport() {
        val current = mutableState.value

        val automatic = suite.automated.map {
            current.results[it.id] ?: CaseResult.Skipped(it.id)
        }

        val manual = suite.manual.map {
            current.answers[it.id] ?: ManualAnswer.NotRun(it.id)
        }

        automatic.filterIsInstance<CaseResult.Failed>().forEach { failed ->
            failed
                .screenshot
                ?.takeIf(Files::isRegularFile)
                ?.let {
                    copyIntoReport(
                        it,
                        it.fileName.toString()
                    )
                }
        }

        val diagnostics = runCatching { suite.diagnostics() }.getOrNull()

        val report = formatReport(suite, environment(), automatic, manual, diagnostics)
        Files.writeString(folders.report.resolve(REPORT), report)

        mutableState.update { it.copy(report = report) }
    }

    private fun copyIntoReport(file: Path, name: String): String {
        Files.copy(file, folders.report.resolve(name), StandardCopyOption.REPLACE_EXISTING)
        return name
    }

    private fun savePosition() = mutableState.value.let {
        position.save(it.tab, it.manualIndex, it.manualStep)
    }

    private fun restoredState(): ManagerState {
        folders.create()
        val saved = position.load()

        val state = ManagerState(
            saved?.tab ?: ManagerTab.AUTOMATIC,
            resultStore.load(),
            manualIndex = saved?.index ?: 0,
            manualStep = saved?.step ?: 0,
            answers = answerStore.load()
        )

        return if (state.tab == ManagerTab.REPORT) state.copy(ManagerTab.MANUAL) else state
    }

    private companion object {
        const val RESULTS = "results.txt"
        const val ANSWERS = "answers.txt"
        const val POSITION = "position.txt"
        const val REPORT = "report.txt"
        const val RUN_LOG = "automatic run output.txt"

        // The steps of the running case the manager lists: enough to follow it, few enough to read.
        const val SHOWN_STEPS = 6
    }
}
