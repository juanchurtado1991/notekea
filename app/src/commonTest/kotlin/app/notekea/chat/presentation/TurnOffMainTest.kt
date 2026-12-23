package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn's work runs in the work's dispatcher, never the UI's; its steps and its history stay with the UI. */
@OptIn(ExperimentalCoroutinesApi::class)
class TurnOffMainTest : ViewModelTestBase() {
    private val work = Marked()
    private val engine = FakeLlmEngine()
    private val asked = mutableListOf<Boolean>()

    private fun answering(onAsked: () -> Unit = {}) {
        engine.reply = { messages ->
            asked += work.isRunning
            onAsked()
            val isRouted = messages.first().text.startsWith(ROUTER_PROMPT)
            if (isRouted) RouteReply.of("ask") else """{"tool":"answer","text":"Nothing yet."}"""
        }
    }

    @Test
    fun `the turn is worked on off the UI, and kept from it`() = runTest(testDispatcher) {
        answering()
        val history = MarkedHistory(work)
        ask(ready(chatViewModel(engine, history = history, work = work), emptyList()), "what is due?")

        assertEquals(
            listOf(true, true, true),
            listOf(asked.isNotEmpty() && asked.all { it }, history.saved.isNotEmpty(), history.saved.none { it })
        )
    }

    @Test
    fun `stopped from the UI in the middle, the turn ends stopped and asks nothing more`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine, work = work), emptyList())
        answering { viewModel.onIntent(ChatIntent.OnStop) }
        val entry = ask(viewModel, "what is due?")
        advanceUntilIdle()
        assertEquals(TurnOutcome.STOPPED to 1, entry.outcome to asked.size)
    }

    // Runs on the test's scheduler, saying while it does.
    private inner class Marked : CoroutineDispatcher() {
        var isRunning = false

        override fun dispatch(context: CoroutineContext, block: Runnable) = testDispatcher.dispatch(
            context,
            Runnable {
                isRunning = true
                block.run()
                isRunning = false
            }
        )
    }

    private class MarkedHistory(
        private val work: Marked,
        private val kept: FakeChatHistoryStore = FakeChatHistoryStore()
    ) : ChatHistoryStore by kept {
        val saved = mutableListOf<Boolean>()

        override suspend fun save(vaultPath: String, conversation: Conversation) {
            saved += work.isRunning
            kept.save(vaultPath, conversation)
        }
    }
}
