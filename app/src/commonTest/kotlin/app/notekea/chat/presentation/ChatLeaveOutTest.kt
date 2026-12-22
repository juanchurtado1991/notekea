package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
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

/** A change unchecked on the card is not made by Do it, and leaves the card (design C, the developer, 2026-12-14). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatLeaveOutTest : ViewModelTestBase() {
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
                    listOf(GROCERIES, CHORES, PROPOSE)[minOf(calls++, 2)]
                }

                else -> {
                    "A short note."
                }
            }
        }
    }

    @Test
    fun `Do it makes only the checked changes, and the card shows what was made`() = runTest(testDispatcher) {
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

        viewModel.onIntent(ChatIntent.OnQuestionChange("create notes Groceries and Chores"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        val id = viewModel.state.value.entries
            .last()
            .id

        viewModel.onIntent(ChatIntent.OnActionStepToggle(id, 1))
        viewModel.onIntent(ChatIntent.OnActionConfirm(id))
        advanceUntilIdle()

        assertEquals(
            listOf(listOf("Groceries"), listOf("Groceries")),
            listOf(
                runner.ran.single().map { it.title },
                viewModel.state.value.entries
                    .last()
                    .action
                    ?.steps
                    .orEmpty()
                    .map { it.title }
            )
        )
    }

    private companion object {
        const val GROCERIES = """{"tool":"create_note","title":"Groceries"}"""
        const val CHORES = """{"tool":"create_note","title":"Chores"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Two notes."}"""
    }
}
