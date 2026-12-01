package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat's history as it is written (the code review of 2026-12-01): a turn once when it is asked and once when it
 * ends, the writes in the order they were asked, so the last one on disk is the newest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryWritesTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine().apply {
        reply = { messages ->
            if (messages.first().text.startsWith(prefix = ROUTER)) TALK else "Hola."
        }
    }

    // How the last turn stood in each conversation written, in the order the writes ended.
    private val written = mutableListOf<TurnOutcome?>()
    private var started = 0

    // The first write takes this long: a slow disk.
    private var firstWriteMillis = 0L

    private val history = object : ChatHistoryStore {
        override suspend fun load(vaultPath: String): Conversation = Conversation()

        override suspend fun save(vaultPath: String, conversation: Conversation) {
            if (started++ == 0) delay(timeMillis = firstWriteMillis)
            written += conversation.turns.lastOrNull()?.outcome
        }

        override suspend fun clear(vaultPath: String) {
            written.clear()
        }
    }

    @Test
    fun `a turn is written once when asked and once when it ends`() = runTest(testDispatcher) {
        asked()

        assertEquals(
            expected = listOf<TurnOutcome?>(TurnOutcome.STOPPED, TurnOutcome.ANSWERED),
            actual = written
        )
    }

    @Test
    fun `a slow write of a turn under way never ends after the write of its end`() =
        runTest(testDispatcher) {
            firstWriteMillis = SLOW_MILLIS
            asked()

            assertEquals(
                expected = TurnOutcome.ANSWERED,
                actual = written.last()
            )
        }

    private fun TestScope.asked() {
        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = history,
            clipboard = FakeTextClipboard()
        )

        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "hola"))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()
    }

    private companion object {
        const val ROUTER = "You say how a request"
        const val TALK = """{"work":"talk","skill":"none"}"""
        const val SLOW_MILLIS = 1_000L
    }
}
