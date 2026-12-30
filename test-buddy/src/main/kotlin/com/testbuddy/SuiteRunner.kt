package com.testbuddy

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.time.TimeSource

public class SuiteRunner(
    private val suite: Suite,
    private val workFolder: Path,
    private val system: HostSystem = HostSystem.current(),
    private val waitMillis: Long = DEFAULT_WAIT_MILLIS
) {
    init {
        // Compose's runDesktopComposeUiTest bounds a case by this property (a minute by default), not the case's
        // timeout.
        if (System.getProperty(TEST_TIMEOUT_PROPERTY) == null) {
            val longest = suite.automated.maxOfOrNull { it.timeout }
            if (longest != null) System.setProperty(TEST_TIMEOUT_PROPERTY, longest.toString())
        }
    }

    private val workspace = CaseWorkspace(workFolder, suite.dataSources)

    public fun run(
        cases: List<AutomatedCase> = suite.automated,
        shouldStop: () -> Boolean = { false },
        onStart: (AutomatedCase) -> Unit = {},
        onStep: (String) -> Unit = {},
        onResult: (CaseResult) -> Unit = {}
    ): List<CaseResult> = cases.map { case ->
        val result = if (shouldStop()) {
            CaseResult.Skipped(case.id)
        } else {
            onStart(case)
            run(case, onStep)
        }

        result.also(onResult)
    }

    public fun run(case: AutomatedCase, onStep: (String) -> Unit = {}): CaseResult {
        if (!case.canRun()) return CaseResult.Skipped(case.id)
        val steps = ArrayDeque<String>()

        val keepStep: (String) -> Unit = { step ->
            steps.addLast(step)
            if (steps.size > KEPT_STEPS) steps.removeFirst()
            onStep(step)
        }

        val folders = workspace.prepare(case.id)
        val started = TimeSource.Monotonic.markNow()

        val (failure, screenshot) = runInApp(case, folders, keepStep)

        workspace.clean(case.id)
        val duration = started.elapsedNow()

        return if (failure == null) {
            CaseResult.Passed(case.id, duration)
        } else {
            CaseResult.Failed(
                case.id,
                describe(failure),
                duration,
                screenshot,
                steps.toList(),
                failure
            )
        }
    }

    private fun runInApp(
        case: AutomatedCase,
        folders: CaseFolders,
        onStep: (String) -> Unit
    ): Pair<Throwable?, Path?> {
        var screenshot: Path? = null

        val failure = runCatching {
            runDesktopComposeUiTest(
                (case.window ?: suite.window).width,
                (case.window ?: suite.window).height,
                testTimeout = case.timeout
            ) {
                setContent { suite.content(folders) }

                try {
                    case.body(
                        CaseScope(
                            this,
                            folders,
                            system,
                            waitMillis,
                            onStep
                        )
                    )
                } catch (failure: Throwable) {
                    screenshot = capture(case.id)
                    throw failure
                }
            }
        }.exceptionOrNull()

        return failure to screenshot
    }

    private fun ComposeUiTest.capture(caseId: String): Path? = runCatching {
        val image = onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage()
        workspace.screenshotFile(caseId = caseId).also { ImageIO.write(image, PNG, it.toFile()) }
    }.getOrNull()

    private fun describe(failure: Throwable): String = when (failure) {
        is CaseFailure -> failure.message.orEmpty()
        else -> "${failure::class.simpleName}: ${failure.message.orEmpty()}".trimEnd(':', ' ')
    }

    private companion object {
        const val PNG = "png"

        const val KEPT_STEPS = 8
        const val DEFAULT_WAIT_MILLIS = 10_000L
        const val TEST_TIMEOUT_PROPERTY = "kotlinx.coroutines.test.default_timeout"
    }
}
