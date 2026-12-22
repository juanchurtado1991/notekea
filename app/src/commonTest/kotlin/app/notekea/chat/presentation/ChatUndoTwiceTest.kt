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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A card's Undo clicked twice takes the plan back once (the code review of 2026-11-22). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatUndoTwiceTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()

    private var calls = 0

    @BeforeTest
    fun setUp() {
        engine.scoreOf = { _, _ -> 1f }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> {
                    """{"work":"write","skill":"none"}"""
                }

                asked.startsWith("You work on a task in the person's notes") -> {
                    if (calls++ == 0) CREATE else PROPOSE
                }

                else -> {
                    "A short note."
                }
            }
        }
    }

    // The code review of 2026-11-22: a second Undo while the first ran undid the plan twice.
    @Test
    fun `Undo clicked twice undoes the plan once, and the card stays undone`() = runTest(testDispatcher) {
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

        viewModel.onIntent(ChatIntent.OnQuestionChange("create a note Groceries"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        val id = viewModel.state.value.entries
            .last()
            .id

        viewModel.onIntent(ChatIntent.OnActionConfirm(id))
        advanceUntilIdle()

        viewModel.onIntent(ChatIntent.OnActionUndo(id))
        viewModel.onIntent(ChatIntent.OnActionUndo(id))
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(1, ActionStatus.UNDONE),
            listOf(
                runner.undone.size,
                viewModel.state.value.entries
                    .last()
                    .action
                    ?.status
            )
        )
    }

    private companion object {
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Groceries."}"""
    }
}
