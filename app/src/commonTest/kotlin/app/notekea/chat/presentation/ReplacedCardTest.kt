package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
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
 * "Créala" while the card of the request before it waited was told it was proposed already, and nothing was made (the
 * Mac probe, 2026-12-08): a message that goes on with a request replaces its waiting card with the one it makes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReplacedCardTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private var calls = 0

    // Whether the second request's turn makes a card, or only answers.
    private var isCarding = true

    // Whether the second request's turn fails in the loop.
    private var isFailing = false

    private fun TestScope.started(follows: String): ChatViewModel {
        engine.scoreOf = { _, _ -> 1f }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = FOLLOW_ASKED) -> """{"follows":"$follows"}"""
                asked.startsWith(prefix = ROUTE_ASKED) -> """{"work":"write","skill":"none"}"""
                asked.startsWith(prefix = LOOP_ASKED) -> loopReply()
                else -> "A short note."
            }
        }

        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard()
        )

        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = emptyList()))
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        return viewModel
    }

    private fun loopReply(): String {
        val call = calls++
        val isSecond = call >= 2
        check(value = !(isSecond && isFailing)) { "The turn broke." }
        if (isSecond && !isCarding) return ANSWER
        return if (call % 2 == 0) CREATE else PROPOSE
    }

    private fun TestScope.statusesAfter(follows: String): List<ActionStatus?> {
        val viewModel = started(follows = follows)

        listOf("create a note Groceries", "do it").forEach { question ->
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = question))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()
        }

        return viewModel.state.value.entries.map { it.action?.status }
    }

    @Test
    fun `a message that goes on with a request replaces its waiting card, one of its own leaves it`() =
        runTest(testDispatcher) {
            assertEquals(
                expected = listOf(
                    listOf<ActionStatus?>(ActionStatus.REPLACED, ActionStatus.PROPOSED),
                    listOf<ActionStatus?>(ActionStatus.PROPOSED, ActionStatus.PROPOSED)
                ),
                actual = listOf(statusesAfter(follows = "yes"), statusesAfter(follows = "no"))
            )
        }

    // The review of the fix: the card is retired only for a card that takes its place.
    @Test
    fun `a follow-up whose turn makes no card leaves the waiting card as it was`() =
        runTest(testDispatcher) {
            isCarding = false

            val (first, second) = statusesAfter(follows = "yes")

            assertEquals(
                expected = listOf(true, false),
                actual = listOf(first == ActionStatus.PROPOSED, second == ActionStatus.PROPOSED)
            )
        }

    // Review 2026-12-11: a turn that failed (or was stopped) left the waiting card replaced, with no Do it.
    @Test
    fun `a follow-up whose turn fails leaves the waiting card as it was`() =
        runTest(testDispatcher) {
            isFailing = true

            val (first, second) = statusesAfter(follows = "yes")

            assertEquals(
                expected = listOf<ActionStatus?>(ActionStatus.PROPOSED, null),
                actual = listOf(first, second)
            )
        }

    private companion object {
        const val ANSWER = """{"tool":"answer","text":"Nothing to add."}"""
        const val FOLLOW_ASKED = "You say whether a person's message"
        const val ROUTE_ASKED = "You say how a request"
        const val LOOP_ASKED = "You work on a task in the person's notes"
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Groceries."}"""
    }
}
