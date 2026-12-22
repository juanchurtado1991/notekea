package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.context.WorkPlace
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.WorkPart
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat knows where the person is when they say so (chips; the place only once added, 2026-12-14). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatWorkTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    private val arepas = WorkContext(
        WorkPlace.NOTE,
        "Recipes/Arepas",
        "Ingredients",
        "2 1/2 cups warm water"
    )

    private var route = TALK

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> route
                asked.startsWith(CALLS) -> """{"tool":"answer","text":"It is short."}"""
                else -> "It is short."
            }
        }
    }

    @Test
    fun `where the person is and what they selected reach the loop and the talk, as one line`() =
        runTest(testDispatcher) {
            val viewModel = started()

            viewModel.onIntent(ChatIntent.OnWorkChange(arepas))
            route = ASK
            asked(viewModel)

            val call = engine.generated.first { it.first().text.startsWith(CALLS) }

            route = TALK
            asked(viewModel)

            assertEquals(
                listOf(true, true),
                listOf(
                    call.last().text.contains(LINE),
                    engine.generated
                        .last()
                        .last()
                        .text
                        .contains(LINE)
                )
            )
        }

    // The developer's smoke of 2026-12-14: with Journal open, notes made from an attachment went to Journal. The place
    // is told only once its chip is added, a selection unless removed, and both end when the person moves on.
    @Test
    fun `the place is told only once added, and no longer after the person moves on`() = runTest(testDispatcher) {
        val viewModel = started()
        val place = arepas.copy(selected = null)

        viewModel.onIntent(ChatIntent.OnWorkChange(place))
        val untold = viewModel.state.value.shared

        viewModel.onIntent(ChatIntent.OnWorkShare)
        viewModel.onIntent(ChatIntent.OnWorkChange(arepas))
        viewModel.onIntent(ChatIntent.OnWorkRemove(WorkPart.SELECTED))
        val added = viewModel.state.value.shared

        val graph = WorkContext(WorkPlace.GRAPH)
        viewModel.onIntent(ChatIntent.OnWorkChange(graph))
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(null, place, null),
            listOf(untold, added, viewModel.state.value.shared)
        )
    }

    @Test
    fun `the context says the place, its section and the selection`() {
        assertEquals(
            listOf(
                LINE + " They selected this text: \"2 1/2 cups warm water\".",
                "What \"here\" or \"this\" means, if the task says so (never what the task is about): the graph view."
            ),
            listOf(
                arepas.described(),
                WorkContext(WorkPlace.GRAPH).described()
            )
        )
    }

    private fun TestScope.started(): ChatViewModel {
        val viewModel = chatViewModel(
            engine,
            FakeNoteContentStore(),
            FakeVectorIndex(),
            FakeTextEmbedder(),
            FakeActionRunner(),
            FakeChatHistoryStore(),
            FakeTextClipboard()
        )

        viewModel.onIntent(ChatIntent.OnNotesChange(listOf(entry("Recipes/Arepas.md"))))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()

        return viewModel
    }

    private fun TestScope.asked(viewModel: ChatViewModel) {
        viewModel.onIntent(ChatIntent.OnQuestionChange("what do you think of this?"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()
    }

    private companion object {
        const val TALK = """{"work":"talk","skill":"none"}"""
        const val ASK = """{"work":"ask","skill":"none"}"""
        const val CALLS = "You work on a task in the person's notes"
        const val LINE =
            "What \"here\" or \"this\" means, if the task says so (never what the task is about): the note " +
                "Recipes/Arepas, at the section \"Ingredients\"."
    }
}
