package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A model that failed in one turn (a prompt over its context, say) is not lost for the chat: the turn that then
 * answers, its Retry, shows the chat ready again.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatModelFailedTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    @Test
    fun `a turn answered after the model failed shows the model ready again`() =
        runTest(testDispatcher) {
            val viewModel = started()
            engine.failure = LlmError.EngineFailed

            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "Hi"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()

            val failed = viewModel.state.value.model
            engine.failure = null

            engine.reply = { messages ->
                val isRoute = messages.first().text.startsWith(prefix = ROUTER)
                if (isRoute) TALK else "Hello."
            }

            val id = viewModel.state.value.entries.single().id
            viewModel.onIntent(intent = ChatIntent.OnRetry(id = id))
            advanceUntilIdle()

            assertEquals(
                expected = listOf(
                    ModelReadiness.FAILED,
                    ModelReadiness.READY,
                    TurnOutcome.ANSWERED
                ),
                actual = listOf(
                    failed,
                    viewModel.state.value.model,
                    viewModel.state.value.entries.single().outcome
                )
            )
        }

    private fun TestScope.started(): ChatViewModel {
        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard()
        )

        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        return viewModel
    }

    private companion object {
        const val ROUTER = "You say how a request"
        const val TALK = """{"work":"talk","skill":"none"}"""
    }
}
