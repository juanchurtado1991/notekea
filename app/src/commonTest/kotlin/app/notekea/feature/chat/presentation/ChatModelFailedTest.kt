package app.notekea.feature.chat.presentation

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatModelFailedTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    @Test
    fun `a turn answered after the model failed shows the model ready again`() = runTest(testDispatcher) {
        val viewModel = started()
        engine.failure = LlmError.EngineFailed

        ask(viewModel, "Hi")

        val failed = viewModel.state.value.model
        engine.failure = null

        engine.reply = { messages ->
            val isRoute = messages.first().text.startsWith(ROUTER_PROMPT)
            if (isRoute) TALK else "Hello."
        }

        val id = viewModel.state.value.entries
            .single()
            .id
        viewModel.onIntent(ChatIntent.OnRetry(id))
        advanceUntilIdle()

        assertEquals(
            listOf(
                ModelReadiness.FAILED,
                ModelReadiness.READY,
                TurnOutcome.ANSWERED
            ),
            listOf(
                failed,
                viewModel.state.value.model,
                viewModel.state.value.entries
                    .single()
                    .outcome
            )
        )
    }

    private fun TestScope.started(): ChatViewModel = ready(chatViewModel(engine))

    private companion object {
        val TALK = RouteReply.of("talk")
    }
}
