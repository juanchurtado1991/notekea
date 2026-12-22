package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatIntent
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
 * The developer, 2026-12-10: what the person asks the chat to remember is kept at once, not left on a card to confirm
 * (third batch cases 3 and 38 ended with the memory only proposed). Any other change still waits for Do it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RememberKeptTest : ViewModelTestBase() {
    private val runner = FakeActionRunner()

    private fun TestScope.statusOf(work: String, change: String, request: String): ActionStatus? {
        var calls = 0
        val engine = FakeLlmEngine()
        engine.scoreOf = { _, _ -> 1f }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> {
                    """{"work":"$work","skill":"none"}"""
                }

                asked.startsWith("You work on a task in the person's notes") -> {
                    if (calls++ == 0) change else PROPOSE
                }

                else -> {
                    "A short note."
                }
            }
        }

        val viewModel = chatViewModel(
            engine,
            FakeNoteContentStore(),
            FakeVectorIndex(),
            FakeTextEmbedder(),
            runner,
            FakeChatHistoryStore(),
            FakeTextClipboard()
        )

        viewModel.onIntent(ChatIntent.OnNotesChange(emptyList()))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()

        viewModel.onIntent(ChatIntent.OnQuestionChange(request))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        replies += viewModel.state.value.entries
            .last()
            .answer
        return viewModel.state.value.entries
            .last()
            .action
            ?.status
    }

    private val replies = mutableListOf<String>()

    @Test
    fun `a line to remember is kept at once, and a new note still waits for Do it`() = runTest(testDispatcher) {
        val remembered = statusOf(
            "organize",
            REMEMBER,
            "remember that my dentist is Dr. Ruiz"
        )

        val created = statusOf(
            "write",
            CREATE,
            "create a note Groceries"
        )

        assertEquals(
            listOf<Any?>(
                ActionStatus.DONE,
                ActionStatus.PROPOSED,
                1,
                "I'll remember that: my dentist is Dr. Ruiz."
            ),
            listOf(remembered, created, runner.ran.size, replies.first())
        )
    }

    private companion object {
        const val REMEMBER = """{"tool":"remember","line":"my dentist is Dr. Ruiz","section":"people"}"""
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
    }
}
