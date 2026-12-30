package app.notekea.feature.chat.presentation

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.replies.HelpGuide
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatHelpTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private var route = ""

    private val guide = HelpGuide.of(
        "# Create a note\ntry: create a note called …\n" +
            "Press {newNote} to create a note."
    )

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            when {
                messages.isPrompt(ROUTER_PROMPT) -> route

                messages.isPrompt(
                    "You are the assistant of Notekea, a notes app that runs on the user's " +
                        "computer. Explain"
                ) -> "Pulsa Ctrl+N."

                messages.isPrompt("You are the assistant of Notekea, a notes app. Say") -> "Recetas y viajes."

                else -> "Las notas tienen recetas."
            }
        }
    }

    private fun List<ChatMessage>.isPrompt(start: String): Boolean = first().text.startsWith(start)

    private fun TestScope.started(): ChatViewModel = ready(
        chatViewModel(engine, runner = runner, guide = guide),
        listOf(entry("Recipes/Arepas.md"), entry("Travel/Lisbon trip.md"))
    )

    @Test
    fun `how to create a note is explained with this system's shortcut, offered, and never done`() =
        runTest(testDispatcher) {
            val viewModel = started()

            route = RouteReply.of("help")

            val entry = ask(viewModel, "¿cómo creo una nota nueva?")

            val helpPrompt = engine.generated
                .last()
                .first()
                .text

            viewModel.onIntent(ChatIntent.OnOfferedClick(entry.id))

            assertEquals(
                listOf<Any?>("Pulsa Ctrl+N.", TurnOutcome.ANSWERED, null, true, "create a note called …"),
                listOf(
                    entry.answer,
                    entry.outcome,
                    entry.action,
                    "Press Ctrl+N to create a note." in helpPrompt,
                    viewModel.state.value.question
                )
            )
        }

    @Test
    fun `what is in the notes is told from the vault's folders and names`() = runTest(testDispatcher) {
        val viewModel = started()
        route = RouteReply.of("overview")

        val entry = ask(viewModel, "explicame que hay en las notas")

        val vault = engine.generated
            .last()
            .first()
            .text

        assertEquals(
            listOf<Any?>("Recetas y viajes.", true, true),
            listOf(entry.answer, "- Recipes (1): Arepas" in vault, "- Travel (1): Lisbon trip" in vault)
        )
    }

    @Test
    fun `in Spanish says the last reply again from the chat so far`() = runTest(testDispatcher) {
        val viewModel = started()
        route = RouteReply.of("overview")

        ask(viewModel, "what is in my notes?")

        route = RouteReply.of("talk")

        val again = ask(viewModel, "en español")

        val talk = engine.generated.last()

        val expected = listOf<Any?>("Las notas tienen recetas.", "Recetas y viajes.", ChatScope.VAULT)

        assertEquals(expected, listOf(again.answer, talk[talk.size - 2].text, again.scope))
    }

    @Test
    fun `a request that follows an answer is asked though it holds an ellipsis`() = runTest(testDispatcher) {
        val viewModel = started()
        route = RouteReply.of("talk")

        ask(viewModel, "hola")

        viewModel.onIntent(
            ChatIntent.OnFollowUp(
                viewModel.state.value.entries
                    .last()
                    .id,
                "Recetas…"
            )
        )

        advanceUntilIdle()

        assertEquals(
            listOf("hola", "Recetas…") to "",
            viewModel.state.value.let { state ->
                state.entries.map { it.question } to state.question
            }
        )
    }
}
