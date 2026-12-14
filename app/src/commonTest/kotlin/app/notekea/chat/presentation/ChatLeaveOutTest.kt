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
                asked.startsWith(prefix = "You say how a request") -> {
                    """{"work":"write","skill":"none"}"""
                }

                asked.startsWith(prefix = "You work on a task in the person's notes") -> {
                    listOf(GROCERIES, CHORES, PROPOSE)[minOf(calls++, 2)]
                }

                else -> {
                    "A short note."
                }
            }
        }
    }

    @Test
    fun `Do it makes only the checked changes, and the card shows what was made`() =
        runTest(testDispatcher) {
            val viewModel = chatViewModel(
                engine = engine,
                store = FakeNoteContentStore(),
                index = FakeVectorIndex(),
                embedder = FakeTextEmbedder(),
                runner = runner,
                history = FakeChatHistoryStore(),
                clipboard = FakeTextClipboard()
            )

            viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = emptyList()))
            viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
            advanceUntilIdle()

            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "create notes Groceries and Chores"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()

            val id = viewModel.state.value.entries.last().id

            viewModel.onIntent(intent = ChatIntent.OnActionStepToggle(id = id, step = 1))
            viewModel.onIntent(intent = ChatIntent.OnActionConfirm(id = id))
            advanceUntilIdle()

            assertEquals(
                expected = listOf(listOf("Groceries"), listOf("Groceries")),
                actual = listOf(
                    runner.ran.single().map { it.title },
                    viewModel.state.value.entries.last().action?.steps.orEmpty().map { it.title }
                )
            )
        }

    private companion object {
        const val GROCERIES = """{"tool":"create_note","title":"Groceries"}"""
        const val CHORES = """{"tool":"create_note","title":"Chores"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Two notes."}"""
    }
}
