package app.notekea.chat.presentation

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A message that goes on with a request replaces its waiting card with the one it makes. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReplacedCardTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private var calls = 0

    // Whether the second request's turn makes a card, or only answers.
    private var isCarding = true

    // Whether the second request's turn fails before it makes anything.
    private var failsSecond = false

    private fun TestScope.started(follows: String): ChatViewModel {
        engine.scoreOf = { _, _ -> 1f }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(FOLLOW_ASKED) -> """{"follows":"$follows"}"""
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("write")
                asked.startsWith(LOOP_PROMPT) -> loopReply()
                else -> "A short note."
            }
        }

        return ready(chatViewModel(engine), emptyList())
    }

    private fun loopReply(): String {
        val call = calls++
        val isSecond = call >= 2
        if (isSecond && failsSecond) error("The turn failed")
        if (isSecond && !isCarding) return ANSWER
        return if (call % 2 == 0) CREATE else PROPOSE
    }

    private fun TestScope.statusesAfter(follows: String): List<ActionStatus?> {
        val viewModel = started(follows)

        listOf("create a note Groceries", "do it").forEach { question ->
            ask(viewModel, question)
        }

        return viewModel.state.value.entries
            .map { it.action?.status }
    }

    @Test
    fun `a message that goes on with a request replaces its waiting card, one of its own leaves it`() =
        runTest(testDispatcher) {
            assertEquals(
                listOf(
                    listOf<ActionStatus?>(ActionStatus.REPLACED, ActionStatus.PROPOSED),
                    listOf<ActionStatus?>(ActionStatus.PROPOSED, ActionStatus.PROPOSED)
                ),
                listOf(statusesAfter("yes"), statusesAfter("no"))
            )
        }

    // The review of the fix: the card is retired only for a card that takes its place.
    @Test
    fun `a follow-up whose turn makes no card leaves the waiting card as it was`() = runTest(testDispatcher) {
        isCarding = false

        val (first, second) = statusesAfter("yes")

        assertEquals(
            listOf(true, false),
            listOf(first == ActionStatus.PROPOSED, second == ActionStatus.PROPOSED)
        )
    }

    // The review of 2026-12-19 (P2): a follow-up that failed or was stopped left the card Replaced, with no Do it.
    @Test
    fun `a follow-up whose turn fails leaves the waiting card as it was`() = runTest(testDispatcher) {
        failsSecond = true

        assertEquals(
            ActionStatus.PROPOSED,
            statusesAfter("yes").first()
        )
    }

    // The joined request kept on the failed turn, its Retry took it for one of its own: the old card stayed pressable.
    @Test
    fun `a follow-up that failed and is tried again still replaces the waiting card`() = runTest(testDispatcher) {
        failsSecond = true
        val viewModel = started("yes")
        listOf("create a note Groceries", "do it").forEach { ask(viewModel, it) }
        val failed = viewModel.state.value.entries
            .last()

        failsSecond = false
        calls = 2
        send(viewModel, ChatIntent.OnRetry(failed.id))

        assertEquals(
            listOf<Any?>(TurnOutcome.FAILED, ActionStatus.REPLACED, ActionStatus.PROPOSED),
            listOf<Any?>(failed.outcome) + viewModel.state.value.entries
                .map { it.action?.status }
        )
    }

    private companion object {
        const val ANSWER = """{"tool":"answer","text":"Nothing to add."}"""
        const val FOLLOW_ASKED = "You say whether a person's message"
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Groceries."}"""
    }
}
