package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change unchecked on the card is not made by Do it, and leaves the card. */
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
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("write")
                }

                asked.startsWith(LOOP_PROMPT) -> {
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
        val viewModel = ready(chatViewModel(engine, runner = runner), emptyList())

        ask(viewModel, "create notes Groceries and Chores")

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
