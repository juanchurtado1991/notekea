package app.notekea.feature.chat.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AnsweringOffersTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private var calls = 0

    private val toolsets = Toolsets(
        mapOf(WorkKind.WEB to listOf(FetchTool({ Outcome.Success(PAGE) }, pagePassagesOf(engine)), AnswerTool()))
    )

    private fun TestScope.answered(): ChatViewModel {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> """{"tool":"fetch","url":"$URL"}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"Big pots, as $URL says."}"""
                else -> "Big pots, as $URL says."
            }
        }

        val viewModel = ready(chatViewModel(engine, runner = runner, toolsets = toolsets))
        ask(viewModel, "what does $URL say of pots?")
        return viewModel
    }

    @Test
    fun `clicked while a turn answers, the save offer stays open and Remember keeps nothing`() =
        runTest(testDispatcher) {
            val viewModel = answered()
            val first = viewModel.state.value.entries
                .single()
            viewModel.onIntent(ChatIntent.OnQuestionChange("and of seeds?"))
            viewModel.onIntent(ChatIntent.OnSend)

            viewModel.onIntent(ChatIntent.OnWebSaveClose(first.id))
            viewModel.onIntent(ChatIntent.OnRemember("Laura is Laura Castro"))
            viewModel.onIntent(ChatIntent.OnFollowUp(first.id, "Laura Castro"))
            advanceUntilIdle()

            val entries = viewModel.state.value.entries

            assertEquals(
                listOf<Any>(true, 2, emptyList<Any>()),
                listOf(entries.first().isSaveOffered, entries.size, runner.ran)
            )
        }

    @Test
    fun `New note asks for the note and closes the offer, and asks nothing while a turn answers`() =
        runTest(testDispatcher) {
            val viewModel = answered()
            val first = viewModel.state.value.entries
                .single()
            viewModel.onIntent(ChatIntent.OnQuestionChange("and of seeds?"))
            viewModel.onIntent(ChatIntent.OnSend)
            viewModel.onIntent(ChatIntent.OnWebSave(first.id, SAVE))

            val during = viewModel.state.value.entries.map {
                it.isSaveOffered to it.question
            }

            advanceUntilIdle()
            viewModel.onIntent(ChatIntent.OnWebSave(first.id, SAVE))
            advanceUntilIdle()

            val after = viewModel.state.value.entries.map {
                it.isSaveOffered to it.question
            }

            assertEquals(
                listOf(true, false, SAVE),
                listOf(during.first().first, after.first().first, after.last().second)
            )
        }

    private companion object {
        const val URL = "https://example.org/tomatoes"
        const val PAGE = "Tomatoes grow well in big pots."
        const val SAVE = "Write a new note with what these pages say"
    }
}
