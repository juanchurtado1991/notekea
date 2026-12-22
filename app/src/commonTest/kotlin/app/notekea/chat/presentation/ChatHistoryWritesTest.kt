package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn is written when asked and when it ends, the writes in order, so the last one on disk is the newest. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryWritesTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine().apply {
        reply = { messages ->
            if (messages.first().text.startsWith(ROUTER_PROMPT)) TALK else "Hola."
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
            if (started++ == 0) delay(firstWriteMillis)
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
            listOf<TurnOutcome?>(TurnOutcome.STOPPED, TurnOutcome.ANSWERED),
            written
        )
    }

    @Test
    fun `a slow write of a turn under way never ends after the write of its end`() = runTest(testDispatcher) {
        firstWriteMillis = SLOW_MILLIS
        asked()

        assertEquals(
            TurnOutcome.ANSWERED,
            written.last()
        )
    }

    private fun TestScope.asked() {
        val viewModel = ready(chatViewModel(engine, history = history))
        ask(viewModel, "hola")
    }

    private companion object {
        val TALK = RouteReply.of("talk")
        const val SLOW_MILLIS = 1_000L
    }
}
