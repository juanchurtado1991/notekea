package app.notekea.settings.presentation.help

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.settings.domain.FindSettingUseCase
import app.notekea.settings.domain.SettingsHelpError
import app.notekea.settings.domain.SettingsHelpStep
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A closed dialog kept its spotlight, a reply's words jumped sections, and errors were mute. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsHelpRegressionTest : ViewModelTestBase() {
    private val model = FakeLlmEngine()

    @Test
    fun `closing Settings leaves nothing to show when it opens again`() = runTest(testDispatcher) {
        model.reply = { """{"setting":"APPEARANCE_MODE"}""" }

        val viewModel = SettingsHelpViewModel(
            { _, _, _ -> flowOf(SettingsHelpStep.Reply("Mode is in Appearance.")) },
            FindSettingUseCase(model),
            FakeModelReadinessSource()
        )

        ask(viewModel, "dark mode", SettingsTopic.GENERAL)
        val shown = viewModel.state.value.spotlight
            ?.place
        viewModel.onIntent(SettingsHelpIntent.OnClose)

        assertEquals(
            SettingsPlace.APPEARANCE_MODE to null,
            shown to viewModel.state.value.spotlight
        )
    }

    @Test
    fun `a reply's words show no setting, and a question asks for its setting once`() = runTest(testDispatcher) {
        model.reply = { messages ->
            val isReply = "Medium" in messages.last().text
            if (isReply) """{"setting":"APPEARANCE_MODE"}""" else """{"setting":"NONE"}"""
        }

        val viewModel = SettingsHelpViewModel(
            { _, _, _ ->
                flowOf(SettingsHelpStep.Reply("Claro, el tamaño Medium va bien en esta computadora."))
            },
            FindSettingUseCase(model),
            FakeModelReadinessSource()
        )

        ask(viewModel, "¿qué elijo?", SettingsTopic.AI_MODEL)

        assertEquals(null to 1, viewModel.state.value.spotlight to model.generated.size)
    }

    @Test
    fun `any failure says so under the question`() = runTest(testDispatcher) {
        val viewModel = SettingsHelpViewModel(
            { _, _, _ ->
                flow { error("The guide could not be read") }
            },
            FindSettingUseCase(model),
            FakeModelReadinessSource()
        )

        ask(viewModel, "what is sync?", SettingsTopic.SYNC)

        assertEquals(
            SettingsHelpError.ModelFailed to false,
            viewModel.state.value.error to viewModel.state.value.isAnswering
        )
    }

    private fun TestScope.ask(
        viewModel: SettingsHelpViewModel,
        question: String,
        topic: SettingsTopic
    ) {
        viewModel.onIntent(SettingsHelpIntent.OnDraftChange(question))
        viewModel.onIntent(SettingsHelpIntent.OnAsk(topic))
        runCurrent()
    }
}
