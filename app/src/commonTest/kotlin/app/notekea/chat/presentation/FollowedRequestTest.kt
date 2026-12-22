package app.notekea.chat.presentation

import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TaskChoice
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A message that only goes on with the request before it is worked on with that request. */
@OptIn(ExperimentalCoroutinesApi::class)
class FollowedRequestTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    private fun TestScope.started(
        follows: String,
        work: String = "talk",
        searches: String = "no"
    ): ChatViewModel {
        engine.reply = { messages ->
            val system = messages.first().text

            when {
                system.startsWith(FOLLOW_ASKED) -> {
                    """{"follows":"$follows"}"""
                }

                system.startsWith(OFFER_ASKED) -> {
                    """{"searches":"$searches"}"""
                }

                system.startsWith(ANSWERS_ASKED) -> {
                    """{"holds":"nothing"}"""
                }

                system.startsWith(PERSON_ASKED) -> {
                    """{"person":"no"}"""
                }

                system.startsWith(LOOP_PROMPT) && work == "ask" -> {
                    if ("nothing found" in messages.last().text) NOTHING_FOUND else SEARCHED
                }

                system.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of(work)
                }

                system.startsWith(LOOP_PROMPT) -> {
                    """{"tool":"open_note","note":"Books/Deep Work"}"""
                }

                else -> {
                    "Two ideas: focus is rare, and meetings break it."
                }
            }
        }

        return ready(chatViewModel(engine), listOf(entry("Books/Deep Work.md")))
    }

    // The requests the router was asked to route, in order.
    private fun routed(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(ROUTER_PROMPT) }
        .map { it.last().text }

    private fun followsAsked(): Int = engine.generated.count {
        it.first().text.startsWith(FOLLOW_ASKED)
    }

    @Test
    fun `a message that goes on with the requests before it is routed with them, its words no pasted text`() =
        runTest(testDispatcher) {
            val viewModel = started("yes")

            ask(viewModel, EARLIER)
            ask(viewModel, "créala")
            ask(viewModel, "en Recipes")

            val joined = "$EARLIER\n\nGoing on with it: créala"
            val chained = "$joined\n\nGoing on with it: en Recipes"

            assertEquals(
                listOf(listOf("Request: $EARLIER", "Request: $joined", "Request: $chained"), null),
                listOf(routed(), TurnTask(EARLIER).goingOn("créala").goingOn("en Recipes").given)
            )
        }

    @Test
    fun `a message of its own is routed alone, and the chat's first is never asked whether it follows`() =
        runTest(testDispatcher) {
            val viewModel = started("no")

            ask(viewModel, EARLIER)
            ask(viewModel, "what is in my reading list?")

            assertEquals(
                listOf(listOf("Request: $EARLIER", "Request: what is in my reading list?"), 1),
                listOf(routed(), followsAsked())
            )
        }

    @Test
    fun `a message after a note was shown is routed alone, so the note is not opened again`() =
        runTest(testDispatcher) {
            val viewModel = started("yes", "app")

            ask(viewModel, "abre la nota de Deep Work")
            ask(viewModel, "conecta las notas relacionadas")

            assertEquals(
                listOf(
                    listOf("Request: abre la nota de Deep Work", "Request: conecta las notas relacionadas"),
                    0
                ),
                listOf(routed(), followsAsked())
            )
        }

    // Held-out 2, batch 20a: "y de viajes cuanto me queda" after "cuanto llevo gastado este año?" was taken as
    // going on with it, and "ponle un total a la tabla" then went on with two questions, so it only answered.
    @Test
    fun `the router is told a question of its own does not go on with the one before it`() = runTest(testDispatcher) {
        val viewModel = started("no")

        ask(viewModel, "cuanto llevo gastado este año?")
        ask(viewModel, "y de viajes cuanto me queda")

        val told = engine
            .generated
            .first { it.first().text.startsWith(FOLLOW_ASKED) }
            .first()
            .text

        assertEquals(
            true,
            "asks a question of its own in full" in told
        )
    }

    // Practice web 3, 4 and 12 (2026-12-15): "dale" to the web offered searched the notes again and offered it again.
    @Test
    fun `a yes to the web offered asks what the offer's button asks, another message does not`() =
        runTest(testDispatcher) {
            val requests = listOf("yes", "no").map { searches ->
                val viewModel = started("no", "ask", searches)
                ask(viewModel, "cual es la capital de australia")
                ask(viewModel, "dale")
                routed().last()
            }

            assertEquals(
                listOf(
                    "Request: Search the web: cual es la capital de australia",
                    "Request: dale"
                ),
                requests
            )
        }

    // The button's request was known by its English or Spanish label, and its question asked again of the model.
    @Test
    fun `the offer's button searches the web in any language of the app, as a yes does`() = runTest(testDispatcher) {
        val viewModel = started("yes", "ask")
        ask(viewModel, "cual es la capital de australia")

        val offering = viewModel.state.value.entries
            .last()
        val asked = followsAsked()
        viewModel.onIntent(ChatIntent.OnWebSearch(offering.id, "Im Internet suchen: australia"))
        advanceUntilIdle()

        val entry = viewModel.state.value.entries
            .last()

        assertEquals(
            listOf(
                "Im Internet suchen: australia",
                "Request: Search the web: cual es la capital de australia",
                TaskChoice.Web,
                asked
            ),
            listOf(entry.question, routed().last(), entry.task.choice, followsAsked())
        )
    }

    private companion object {
        const val EARLIER = "qué ideas principales tiene mi nota de Deep Work? quiero guardarlas en una nota nueva"
        const val FOLLOW_ASKED = "You say whether a person's message"
        const val OFFER_ASKED = "A notes app did not find what a person asked"
        const val ANSWERS_ASKED = "Say how much of what the task asks"
        const val PERSON_ASKED = "You say whether a request asks to find out about a private person"
        const val SEARCHED = """{"tool":"search","query":"australia"}"""
        const val NOTHING_FOUND = """{"tool":"answer","text":"The notes do not say it."}"""
    }
}
