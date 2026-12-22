package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.Outcome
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
 * The offers under an answer clicked while a newer turn answers (the review of 2026-12-19, P4): the request is
 * dropped, as a second turn never runs beside one, and so is what goes with it; the offer stays open.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnsweringOffersTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private var calls = 0

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                FetchTool(
                    { Outcome.Success(PAGE) },
                    pagePassagesOf(engine)
                ),
                AnswerTool()
            )
        )
    )

    private fun TestScope.answered(): ChatViewModel {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER) -> """{"work":"web","skill":"none"}"""
                asked.startsWith(CALLS) && calls++ == 0 -> """{"tool":"fetch","url":"$URL"}"""
                asked.startsWith(CALLS) -> """{"tool":"answer","text":"Big pots, as $URL says."}"""
                else -> "Big pots, as $URL says."
            }
        }

        val viewModel = chatViewModel(
            engine,
            FakeNoteContentStore(),
            FakeVectorIndex(),
            FakeTextEmbedder(),
            runner,
            FakeChatHistoryStore(),
            FakeTextClipboard(),
            toolsets = toolsets
        )

        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnQuestionChange("what does $URL say of pots?"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()
        return viewModel
    }

    // The offer's No, and an answer chosen with Remember ticked, under the first turn while the second answers.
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
        const val ROUTER = "You say how a request"
        const val CALLS = "You work on a task in the person's notes"
        const val URL = "https://example.org/tomatoes"
        const val PAGE = "Tomatoes grow well in big pots."
        const val SAVE = "Write a new note with what these pages say"
    }
}
