package app.notekea.settings.presentation.help

import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.settings.domain.SettingsHelpError
import app.notekea.settings.domain.SettingsHelpExchange
import app.notekea.settings.domain.SettingsHelpStep
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings → Sync's help (the developer's request of 2026-11-11): questions answered, follow-ups, no model, Stop. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsHelpViewModelTest : ViewModelTestBase() {
    @Test
    fun `a question is answered under it, and the next one is asked with it`() = runTest(testDispatcher) {
        val asked = mutableListOf<List<SettingsHelpExchange>>()

        val viewModel = SettingsHelpViewModel(
            { question, _, history ->
                asked += history
                flowOf(
                    SettingsHelpStep.Writing("A key"),
                    SettingsHelpStep.Done("A key for $question")
                )
            },
            FakeModelReadinessSource()
        )

        ask(viewModel, "what is GitHub?")

        ask(viewModel, "is it free?")

        assertEquals(
            listOf<Any?>(
                listOf(
                    SettingsHelpExchange(
                        "what is GitHub?",
                        "A key for what is GitHub?"
                    ),
                    SettingsHelpExchange(
                        "is it free?",
                        "A key for is it free?"
                    )
                ),
                listOf(
                    SettingsHelpExchange(
                        "what is GitHub?",
                        "A key for what is GitHub?"
                    )
                ),
                false,
                ""
            ),
            listOf(
                viewModel.state.value.exchanges,
                asked.last(),
                viewModel.state.value.isAnswering,
                viewModel.state.value.draft
            )
        )
    }

    @Test
    fun `without a model it says so, and an empty question is not asked`() = runTest(testDispatcher) {
        var calls = 0

        val viewModel = SettingsHelpViewModel(
            { _, _, _ ->
                calls++
                flowOf(SettingsHelpStep.Failed(SettingsHelpError.NoModel))
            },
            FakeModelReadinessSource()
        )

        ask(viewModel, "   ")

        ask(viewModel, "what is a token?")

        assertEquals(
            listOf<Any?>(1, SettingsHelpError.NoModel, false),
            viewModel.state.value.let { listOf(calls, it.error, it.isAnswering) }
        )
    }

    @Test
    fun `Stop keeps the reply as written so far`() = runTest(testDispatcher) {
        val viewModel = SettingsHelpViewModel(
            { _, _, _ ->
                flow {
                    emit(SettingsHelpStep.Writing("GitHub is"))
                    awaitCancellation()
                }
            },
            FakeModelReadinessSource()
        )

        ask(viewModel, "what is GitHub?")

        val writing = viewModel.state.value.isAnswering
        viewModel.onIntent(SettingsHelpIntent.OnStop)
        runCurrent()

        assertEquals(
            listOf<Any?>(true, false, "GitHub is"),
            listOf(
                writing,
                viewModel.state.value.isAnswering,
                viewModel.state.value.exchanges
                    .last()
                    .reply
            )
        )
    }

    // The developer's request of 2026-11-11: the chat opens the setting it is about, as an intent opens a screen.
    @Test
    fun `the setting a question names is shown at once, one its reply names after it, and Show again`() =
        runTest(testDispatcher) {
            val viewModel = SettingsHelpViewModel(
                { _, _, _ ->
                    flowOf(SettingsHelpStep.Done("Paste the access token GitHub gave you."))
                },
                FakeModelReadinessSource()
            )

            ask(viewModel, "¿dónde va la dirección del repositorio?")

            val byQuestion = viewModel.state.value.spotlight

            ask(viewModel, "and then?")

            val byReply = viewModel.state.value.spotlight
            val again = SettingsHelpIntent.OnShow(SettingsPlace.SYNC_ADDRESS)
            viewModel.onIntent(again)

            assertEquals(
                listOf<Any?>(
                    SettingsSpotlight(SettingsPlace.SYNC_ADDRESS, 1),
                    SettingsSpotlight(SettingsPlace.SYNC_TOKEN, 2),
                    SettingsSpotlight(SettingsPlace.SYNC_ADDRESS, 3),
                    listOf(SettingsPlace.SYNC_ADDRESS, SettingsPlace.SYNC_TOKEN)
                ),
                listOf(
                    byQuestion,
                    byReply,
                    viewModel.state.value.spotlight,
                    viewModel.state.value.exchanges
                        .map { it.place }
                )
            )
        }

    @Test
    fun `without a model the setting a question names is still shown`() = runTest(testDispatcher) {
        val viewModel = SettingsHelpViewModel(
            { _, _, _ ->
                flowOf(SettingsHelpStep.Failed(SettingsHelpError.NoModel))
            },
            FakeModelReadinessSource()
        )

        ask(viewModel, "how do I change the theme?")

        assertEquals(
            SettingsPlace.APPEARANCE_THEME,
            viewModel.state.value.spotlight
                ?.place
        )
    }

    // Regression (the developer, 2026-12-18): with a model that cannot answer, the field took a question anyway.
    @Test
    fun `while the model cannot answer no question is asked, and it can once the model is ready`() =
        runTest(testDispatcher) {
            var calls = 0
            val readiness = FakeModelReadinessSource(ModelReadiness.NOT_ENOUGH_MEMORY)

            val viewModel = SettingsHelpViewModel(
                { _, _, _ ->
                    calls++
                    flowOf(SettingsHelpStep.Done("In Appearance."))
                },
                readiness
            )

            runCurrent()
            ask(viewModel, "where is the theme?")

            val blocked = listOf(viewModel.state.value.model, calls, viewModel.state.value.exchanges.size)

            readiness.readiness.value = ModelReadiness.READY
            runCurrent()
            ask(viewModel, "where is the theme?")

            assertEquals(
                listOf<Any>(ModelReadiness.NOT_ENOUGH_MEMORY, 0, 0, 1, 1),
                blocked + listOf(calls, viewModel.state.value.exchanges.size)
            )
        }

    private fun TestScope.ask(viewModel: SettingsHelpViewModel, question: String) {
        viewModel.onIntent(SettingsHelpIntent.OnDraftChange(question))
        viewModel.onIntent(SettingsHelpIntent.OnAsk(SettingsTopic.SYNC))
        runCurrent()
    }
}
