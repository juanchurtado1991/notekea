package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.work.AnswerTool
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
        byKind = mapOf(
            WorkKind.WEB to listOf(
                FetchTool(
                    pageReader = { Outcome.Success(value = PAGE) },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                AnswerTool()
            )
        )
    )

    private fun TestScope.answered(): ChatViewModel {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = ROUTER) -> """{"work":"web","skill":"none"}"""
                asked.startsWith(prefix = CALLS) && calls++ == 0 -> """{"tool":"fetch","url":"$URL"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"Big pots, as $URL says."}"""
                else -> "Big pots, as $URL says."
            }
        }

        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = runner,
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard(),
            toolsets = toolsets
        )

        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "what does $URL say of pots?"))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()
        return viewModel
    }

    // The offer's No, and an answer chosen with Remember ticked, under the first turn while the second answers.
    @Test
    fun `clicked while a turn answers, the save offer stays open and Remember keeps nothing`() =
        runTest(testDispatcher) {
            val viewModel = answered()
            val first = viewModel.state.value.entries.single()
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "and of seeds?"))
            viewModel.onIntent(intent = ChatIntent.OnSend)

            viewModel.onIntent(intent = ChatIntent.OnWebSaveClose(id = first.id))
            viewModel.onIntent(intent = ChatIntent.OnRemember(line = "Laura is Laura Castro"))
            viewModel.onIntent(intent = ChatIntent.OnFollowUp(id = first.id, text = "Laura Castro"))
            advanceUntilIdle()

            val entries = viewModel.state.value.entries

            assertEquals(
                expected = listOf<Any>(true, 2, emptyList<Any>()),
                actual = listOf(entries.first().isSaveOffered, entries.size, runner.ran)
            )
        }

    @Test
    fun `New note asks for the note and closes the offer, and asks nothing while a turn answers`() =
        runTest(testDispatcher) {
            val viewModel = answered()
            val first = viewModel.state.value.entries.single()
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "and of seeds?"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            viewModel.onIntent(intent = ChatIntent.OnWebSave(id = first.id, request = SAVE))

            val during = viewModel.state.value.entries.map {
                it.isSaveOffered to it.question
            }

            advanceUntilIdle()
            viewModel.onIntent(intent = ChatIntent.OnWebSave(id = first.id, request = SAVE))
            advanceUntilIdle()

            val after = viewModel.state.value.entries.map {
                it.isSaveOffered to it.question
            }

            assertEquals(
                expected = listOf(true, false, SAVE),
                actual = listOf(during.first().first, after.first().first, after.last().second)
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
