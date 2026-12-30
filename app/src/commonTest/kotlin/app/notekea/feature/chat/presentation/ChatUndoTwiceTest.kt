package app.notekea.feature.chat.presentation

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatIntent
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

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
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("write")
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    if (calls++ == 0) CREATE else PROPOSE
                }

                else -> {
                    "A short note."
                }
            }
        }
    }

    @Test
    fun `Undo clicked twice undoes the plan once, and the card stays undone`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine, runner = runner), emptyList())

        ask(viewModel, "create a note Groceries")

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

    @Test
    fun `a change that breaks ends the card as failed, and so does its Undo`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine, runner = runner), emptyList())

        fun action() = viewModel.state.value.entries
            .last()
            .action
            ?.let { it.status to it.problem }

        ask(viewModel, "create a note Groceries")
        val id = viewModel.state.value.entries
            .last()
            .id

        runner.broken = IllegalStateException("the disk is gone")
        send(viewModel, ChatIntent.OnActionConfirm(id))
        val broken = action()

        calls = 0
        runner.broken = null
        ask(viewModel, "create a note Groceries")
        val next = viewModel.state.value.entries
            .last()
            .id
        send(viewModel, ChatIntent.OnActionConfirm(next))
        runner.broken = IllegalStateException("the disk is gone")
        send(viewModel, ChatIntent.OnActionUndo(next))

        assertEquals(
            listOf<Any?>(
                ActionStatus.FAILED to ActionProblem.Broken,
                ActionStatus.FAILED to ActionProblem.CannotUndo
            ),
            listOf(broken, action())
        )
    }

    private companion object {
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Groceries."}"""
    }
}
