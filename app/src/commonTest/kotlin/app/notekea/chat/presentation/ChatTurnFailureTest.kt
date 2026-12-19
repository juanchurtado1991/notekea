package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.ClippedPage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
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
 * A turn whose work fails unexpectedly (the code review of 2026-12-01): only the model's own failure tells the chat
 * the model failed, and a failure of the work after a turn leaves the turn as it ended.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatTurnFailureTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val history = FakeChatHistoryStore()

    // The vault's web sources cannot be listed: the work after a turn not found fails.
    private val sites = object : SourceSites {
        override suspend fun sitesOf(vaultPath: String): List<String> = error(UNREADABLE)

        override suspend fun pagesFor(
            vaultPath: String,
            question: String,
            onProgress: suspend (PageProgress) -> Unit
        ): List<SourcePage> = emptyList()

        override suspend fun clip(
            vaultPath: String,
            pages: List<SourcePage>,
            onProgress: suspend (PageProgress) -> Unit
        ): List<ClippedPage> = emptyList()
    }

    @Test
    fun `a failure of the work after a turn leaves the turn as it ended and the model ready`() =
        runTest(testDispatcher) {
            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(prefix = ROUTER) -> ASK
                    asked.startsWith(prefix = CALLS) -> NOT_FOUND_CALL
                    else -> "NOT_FOUND"
                }
            }

            val state = asked(question = "how do I open a store?").state.value

            assertEquals(
                expected = TurnOutcome.NOT_FOUND to ModelReadiness.READY,
                actual = state.entries.single().outcome to state.model
            )
        }

    // The review of 2026-12-19 (P6): the failure skipped the history's write, which held the turn as answering.
    @Test
    fun `a failure of the work after a turn still keeps the turn in the history as it ended`() =
        runTest(testDispatcher) {
            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(prefix = ROUTER) -> ASK
                    asked.startsWith(prefix = CALLS) -> NOT_FOUND_CALL
                    else -> "NOT_FOUND"
                }
            }

            asked(question = "how do I open a store?")

            assertEquals(
                expected = listOf(TurnOutcome.NOT_FOUND),
                actual = history.turns.values.single().map { it.outcome }
            )
        }

    @Test
    fun `a failure of the answer that is not the model's ends the turn failed, the model still ready`() =
        runTest(testDispatcher) {
            engine.reply = { error(UNREADABLE) }

            val state = asked(question = "how do I open a store?").state.value

            assertEquals(
                expected = TurnOutcome.FAILED to ModelReadiness.READY,
                actual = state.entries.single().outcome to state.model
            )
        }

    private fun TestScope.asked(question: String): ChatViewModel {
        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = history,
            clipboard = FakeTextClipboard(),
            sourceSites = sites
        )

        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = question))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()

        return viewModel
    }

    private companion object {
        const val ROUTER = "You say how a request"
        const val CALLS = "You work on a task in the person's notes"
        const val ASK = """{"work":"ask","skill":"none"}"""
        const val NOT_FOUND_CALL = """{"tool":"answer","text":"NOT_FOUND"}"""
        const val UNREADABLE = "The vault's folder could not be read"
    }
}
