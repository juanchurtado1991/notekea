package app.notekea.chat.presentation

import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.context.WorkPlace
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.WorkPart
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat knows where the person is when they say so. */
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
                asked.startsWith(ROUTER_PROMPT) -> route
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"It is short."}"""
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

            val call = engine.generated.first { it.isLoopCall() }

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

    private fun TestScope.started(): ChatViewModel = ready(chatViewModel(engine), listOf(entry("Recipes/Arepas.md")))

    private fun TestScope.asked(viewModel: ChatViewModel) {
        ask(viewModel, "what do you think of this?")
    }

    private companion object {
        val TALK = RouteReply.of("talk")
        val ASK = RouteReply.of("ask")
        const val LINE =
            "What \"here\" or \"this\" means, if the task says so (never what the task is about): the note " +
                "Recipes/Arepas, at the section \"Ingredients\"."
    }
}
