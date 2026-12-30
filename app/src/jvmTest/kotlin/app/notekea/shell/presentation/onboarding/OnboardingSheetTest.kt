package app.notekea.shell.presentation.onboarding

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.llm.domain.ModelSize
import app.notekea.feature.ai.presentation.manager.ModelManagerState
import app.notekea.feature.ai.presentation.manager.ModelRow
import app.notekea.feature.vault.domain.VaultError
import app.notekea.feature.vault.presentation.welcome.WelcomeState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class OnboardingSheetTest {
    private fun ComposeUiTest.show(
        models: ModelManagerState,
        step: OnboardingStep = OnboardingStep.AI,
        actions: OnboardingActions = OnboardingActions(),
        welcome: WelcomeState = WelcomeState(PreviewPlatformConventions.linux)
    ) = setContent {
        NotekeaTheme(false) {
            OnboardingSheet(step, actions, welcome, OnboardingAi.of(models))
        }
    }

    private fun ComposeUiTest.countOf(text: String) = onAllNodesWithText(text, true).fetchSemanticsNodes().size

    @Test
    fun `the size offered is all that is downloaded, the search model with it`() = runComposeUiTest {
        show(models())

        assertEquals(listOf(1, 1, 1, 0), listOf("6.5 GB", "Beta", DOWNLOAD, SLOW).map { countOf(it) })
    }

    @Test
    fun `the welcome says in words that the chat can be wrong`() = runComposeUiTest {
        show(models())

        assertEquals(1, countOf("can get things wrong"))
    }

    @Test
    fun `a computer with no graphics card the AI can use is told it will be slow before downloading`() =
        runComposeUiTest {
            show(models(runsOnGpu = false))

            assertEquals(listOf(1, 1), listOf(SLOW, DOWNLOAD).map { countOf(it) })
        }

    @Test
    fun `a computer the chat does not fit is told so, and offered only to start`() = runComposeUiTest {
        var finished = 0
        show(models(fits = false), actions = OnboardingActions(onFinish = { finished++ }))

        val shown = listOf("needs 16 GB of memory and this computer has 8 GB", DOWNLOAD, "Not now").map { countOf(it) }
        onNodeWithText("Start").performClick()

        assertEquals(listOf(1, 0, 0) to 1, shown to finished)
    }

    @Test
    fun `choosing the notes says what of Obsidian does not work`() = runComposeUiTest {
        show(models(), OnboardingStep.NOTES)

        assertEquals(1, countOf("Dataview"))
    }

    @Test
    fun `a folder that cannot be opened is said beside the choices, and can be closed`() = runComposeUiTest {
        var closed = 0
        val welcome = WelcomeState(PreviewPlatformConventions.linux, error = VaultError.FolderMissing("/notes"))
        show(models(), OnboardingStep.NOTES, OnboardingActions(onErrorDismiss = { closed++ }), welcome)

        val shown = listOf("Locate", "Dataview").map { countOf(it) }
        onNodeWithText("Dismiss").performClick()

        assertEquals(listOf(1, 0) to 1, shown to closed)
    }

    @Test
    fun `while a folder is opened the choices wait, and it is said`() = runComposeUiTest {
        var opened = 0
        val welcome = WelcomeState(PreviewPlatformConventions.linux, isBusy = true)
        show(models(), OnboardingStep.NOTES, OnboardingActions(onOpenFolder = { opened++ }), welcome)
        onNodeWithText("Open a folder", true).performClick()

        assertEquals(1 to 0, countOf(BUSY) to opened)
    }

    private fun models(fits: Boolean = true, runsOnGpu: Boolean = true) = ModelManagerState(
        memoryGb = if (fits) 16 else 8,
        leastMemoryGb = 16,
        models = listOf(
            ModelRow(
                ModelSize.COMPACT,
                "Gemma",
                6_022_684_480,
                false,
                fits,
                16,
                runsOnGpu = runsOnGpu
            )
        ),
        recommended = ModelSize.COMPACT.takeIf { fits },
        rerankerBytes = 438_376_864
    )

    private companion object {
        const val BUSY = "Opening vault"
        const val DOWNLOAD = "Download and start"
        const val SLOW = "answers will be slow"
    }
}
