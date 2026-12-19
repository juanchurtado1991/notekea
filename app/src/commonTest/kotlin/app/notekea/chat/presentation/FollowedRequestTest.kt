package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.writing.PastedText
import app.notekea.chat.presentation.model.ChatIntent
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
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "créala" after "…quiero guardarlas en una nota nueva" made an empty note (dogfood 2026-12-08): a message that only
 * goes on with the request before it is worked on with that request.
 */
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
                system.startsWith(prefix = FOLLOW_ASKED) -> """{"follows":"$follows"}"""

                system.startsWith(prefix = OFFER_ASKED) -> """{"searches":"$searches"}"""

                system.startsWith(prefix = ANSWERS_ASKED) -> """{"holds":"nothing"}"""

                system.startsWith(prefix = PERSON_ASKED) -> """{"person":"no"}"""

                system.startsWith(prefix = LOOP_ASKED) && work == "ask" ->
                    if ("nothing found" in messages.last().text) NOTHING_FOUND else SEARCHED

                system.startsWith(prefix = ROUTE_ASKED) -> """{"work":"$work","skill":"none"}"""

                system.startsWith(prefix = LOOP_ASKED) -> """{"tool":"open_note","note":"Books/Deep Work"}"""

                else -> "Two ideas: focus is rare, and meetings break it."
            }
        }

        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard()
        )

        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = listOf(entry(path = "Books/Deep Work.md"))))
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.asked(viewModel: ChatViewModel, question: String) {
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = question))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()
    }

    // The requests the router was asked to route, in order.
    private fun routed(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(prefix = ROUTE_ASKED) }
        .map { it.last().text }

    private fun followsAsked(): Int = engine.generated.count {
        it.first().text.startsWith(prefix = FOLLOW_ASKED)
    }

    @Test
    fun `a message that goes on with the requests before it is routed with them, its words no pasted text`() =
        runTest(testDispatcher) {
            val viewModel = started(follows = "yes")

            asked(viewModel = viewModel, question = EARLIER)
            asked(viewModel = viewModel, question = "créala")
            asked(viewModel = viewModel, question = "en Recipes")

            val joined = "$EARLIER${PastedText.GOES_ON}créala"
            val chained = "$joined${PastedText.GOES_ON}en Recipes"

            assertEquals(
                expected = listOf(listOf("Request: $EARLIER", "Request: $joined", "Request: $chained"), null),
                actual = listOf(routed(), PastedText.of(request = chained))
            )
        }

    @Test
    fun `a message of its own is routed alone, and the chat's first is never asked whether it follows`() =
        runTest(testDispatcher) {
            val viewModel = started(follows = "no")

            asked(viewModel = viewModel, question = EARLIER)
            asked(viewModel = viewModel, question = "what is in my reading list?")

            assertEquals(
                expected = listOf(listOf("Request: $EARLIER", "Request: what is in my reading list?"), 1),
                actual = listOf(routed(), followsAsked())
            )
        }

    @Test
    fun `a message after a note was shown is routed alone, so the note is not opened again`() =
        runTest(testDispatcher) {
            val viewModel = started(follows = "yes", work = "app")

            asked(viewModel = viewModel, question = "abre la nota de Deep Work")
            asked(viewModel = viewModel, question = "conecta las notas relacionadas")

            assertEquals(
                expected = listOf(
                    listOf("Request: abre la nota de Deep Work", "Request: conecta las notas relacionadas"),
                    0
                ),
                actual = listOf(routed(), followsAsked())
            )
        }

    // Held-out 2, batch 20a: "y de viajes cuanto me queda" after "cuanto llevo gastado este año?" was taken as
    // going on with it, and "ponle un total a la tabla" then went on with two questions, so it only answered.
    @Test
    fun `the router is told a question of its own does not go on with the one before it`() =
        runTest(testDispatcher) {
            val viewModel = started(follows = "no")

            asked(viewModel = viewModel, question = "cuanto llevo gastado este año?")
            asked(viewModel = viewModel, question = "y de viajes cuanto me queda")

            val told = engine
                .generated
                .first { it.first().text.startsWith(prefix = FOLLOW_ASKED) }
                .first()
                .text

            assertEquals(
                expected = true,
                actual = "asks a question of its own in full" in told
            )
        }

    // Practice web 3, 4 and 12 (2026-12-15): "dale" to the web offered searched the notes again and offered it again.
    @Test
    fun `a yes to the web offered asks what the offer's button asks, another message does not`() =
        runTest(testDispatcher) {
            val requests = listOf("yes", "no").map { searches ->
                val viewModel = started(follows = "no", work = "ask", searches = searches)
                asked(viewModel = viewModel, question = "cual es la capital de australia")
                asked(viewModel = viewModel, question = "dale")
                routed().last()
            }

            assertEquals(
                expected = listOf(
                    "Request: Search the web: cual es la capital de australia",
                    "Request: dale"
                ),
                actual = requests
            )
        }

    private companion object {
        const val EARLIER =
            "qué ideas principales tiene mi nota de Deep Work? quiero guardarlas en una nota nueva"
        const val FOLLOW_ASKED = "You say whether a person's message"
        const val OFFER_ASKED = "A notes app did not find what a person asked"
        const val ANSWERS_ASKED = "Say how much of what the task asks"
        const val PERSON_ASKED = "You say whether a request asks to find out about a private person"
        const val SEARCHED = """{"tool":"search","query":"australia"}"""
        const val NOTHING_FOUND = """{"tool":"answer","text":"The notes do not say it."}"""
        const val ROUTE_ASKED = "You say how a request"
        const val LOOP_ASKED = "You work on a task in the person's notes"
    }
}
