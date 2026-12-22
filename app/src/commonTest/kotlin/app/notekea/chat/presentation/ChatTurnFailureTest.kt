package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.ClippedPage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Only the model's own failure tells the chat the model failed; a failure after a turn leaves the turn as it ended. */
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
                    asked.startsWith(ROUTER_PROMPT) -> ASK
                    asked.startsWith(LOOP_PROMPT) -> NOT_FOUND_CALL
                    else -> "NOT_FOUND"
                }
            }

            val state = asked("how do I open a store?").state.value

            assertEquals(
                TurnOutcome.NOT_FOUND to ModelReadiness.READY,
                state.entries.single().outcome to state.model
            )
        }

    // The review of 2026-12-19 (P6): the failure skipped the history's write, which held the turn as answering.
    @Test
    fun `a failure of the work after a turn still keeps the turn in the history as it ended`() =
        runTest(testDispatcher) {
            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(ROUTER_PROMPT) -> ASK
                    asked.startsWith(LOOP_PROMPT) -> NOT_FOUND_CALL
                    else -> "NOT_FOUND"
                }
            }

            asked("how do I open a store?")

            assertEquals(
                listOf(TurnOutcome.NOT_FOUND),
                history.turns.values
                    .single()
                    .map { it.outcome }
            )
        }

    @Test
    fun `a failure of the answer that is not the model's ends the turn failed, the model still ready`() =
        runTest(testDispatcher) {
            engine.reply = { error(UNREADABLE) }

            val state = asked("how do I open a store?").state.value

            assertEquals(
                TurnOutcome.FAILED to ModelReadiness.READY,
                state.entries.single().outcome to state.model
            )
        }

    private fun TestScope.asked(question: String): ChatViewModel {
        val viewModel = ready(chatViewModel(engine, history = history, sourceSites = sites))
        ask(viewModel, question)

        return viewModel
    }

    private companion object {
        val ASK = RouteReply.of("ask")
        const val NOT_FOUND_CALL = """{"tool":"answer","text":"NOT_FOUND"}"""
        const val UNREADABLE = "The vault's folder could not be read"
    }
}
