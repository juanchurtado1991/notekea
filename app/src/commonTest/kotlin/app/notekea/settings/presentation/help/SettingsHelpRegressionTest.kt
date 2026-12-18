package app.notekea.settings.presentation.help

import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.settings.domain.SettingsTopic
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
    @Test
    fun `closing Settings leaves nothing to show when it opens again`() = runTest(testDispatcher) {
        val viewModel = SettingsHelpViewModel(
            helper = { _, _, _ -> flowOf(SettingsHelpStep.Done(text = "Mode is in Appearance.")) },
            modelReadiness = FakeModelReadinessSource()
        )

        ask(viewModel = viewModel, question = "dark mode", topic = SettingsTopic.GENERAL)
        val shown = viewModel.state.value.spotlight?.place
        viewModel.onIntent(intent = SettingsHelpIntent.OnClose)

        assertEquals(
            expected = SettingsPlace.APPEARANCE_MODE to null,
            actual = shown to viewModel.state.value.spotlight
        )
    }

    @Test
    fun `a reply's words show a setting only in the section open`() = runTest(testDispatcher) {
        val viewModel = SettingsHelpViewModel(
            helper = { _, _, _ ->
                flowOf(SettingsHelpStep.Done(text = "Claro, el tamaño Medium va bien en esta computadora."))
            },
            modelReadiness = FakeModelReadinessSource()
        )

        ask(viewModel = viewModel, question = "¿qué elijo?", topic = SettingsTopic.AI_MODEL)
        val shown = viewModel.state.value.spotlight?.place

        val isInSection = shown == null || shown.topic == SettingsTopic.AI_MODEL
        assertEquals(expected = true, actual = isInSection)
    }

    @Test
    fun `any failure says so under the question`() = runTest(testDispatcher) {
        val viewModel = SettingsHelpViewModel(
            helper = { _, _, _ ->
                flow { error("The guide could not be read") }
            },
            modelReadiness = FakeModelReadinessSource()
        )

        ask(viewModel = viewModel, question = "what is sync?", topic = SettingsTopic.SYNC)

        assertEquals(
            expected = SettingsHelpError.ModelFailed to false,
            actual = viewModel.state.value.error to viewModel.state.value.isAnswering
        )
    }

    private fun TestScope.ask(
        viewModel: SettingsHelpViewModel,
        question: String,
        topic: SettingsTopic
    ) {
        viewModel.onIntent(intent = SettingsHelpIntent.OnDraftChange(text = question))
        viewModel.onIntent(intent = SettingsHelpIntent.OnAsk(topic = topic))
        runCurrent()
    }
}
