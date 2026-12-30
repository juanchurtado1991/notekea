package app.notekea.feature.chat.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatEffect
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatLoopTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    private var route = ROUTE
    private var call = ASK
    private var follows = ""

    private val notes = listOf(entry("Home/Budget 2026.md"), entry("Work/Budget 2026.md"))

    @BeforeTest
    fun setUp() {
        engine.readiness = Outcome.Success(LlmModelInfo())

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> route
                asked.startsWith(LOOP_PROMPT) -> call
                asked.startsWith(FOLLOW_ASKED) -> follows
                else -> "Hello."
            }
        }
    }

    private fun TestScope.asked(
        request: String = "open the budget",
        documentReader: DocumentReader = NoDocuments
    ): ChatViewModel {
        val viewModel = ready(chatViewModel(engine, store, documentReader = documentReader), notes)
        ask(viewModel, request)

        return viewModel
    }

    @Test
    fun `the loop asks back with the answers as buttons, and the one chosen is the next message`() =
        runTest(testDispatcher) {
            val viewModel = asked()

            val asked = viewModel.state.value.entries
                .last()

            viewModel.onIntent(ChatIntent.OnFollowUp(asked.id, asked.options.first()))

            advanceUntilIdle()

            assertEquals(
                listOf("Which budget?", listOf("Home/Budget 2026", "Work/Budget 2026"), "Home/Budget 2026"),
                listOf(
                    asked.answer,
                    asked.options,
                    viewModel.state.value.entries
                        .last()
                        .question
                )
            )
        }

    @Test
    fun `a file dropped after a question back goes with a new request, not as the answer`() = runTest(testDispatcher) {
        val viewModel = asked(documentReader = BudgetFile)
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Budget.txt")))
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnAttachedAsk("Create a note from the attached file"))
        advanceUntilIdle()

        assertEquals(
            "Create a note from the attached file\n\nRent 900",
            viewModel.state.value.entries
                .last()
                .task
                .text
        )
    }

    @Test
    fun `a request from the window is a new task, alone, and what is typed stays`() = runTest(testDispatcher) {
        val viewModel = asked(documentReader = BudgetFile)
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Budget.txt")))
        viewModel.onIntent(ChatIntent.OnQuestionChange("half typed"))
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnRequest("Make study cards of the folder Work"))
        advanceUntilIdle()
        val state = viewModel.state.value
        val shown = listOf(
            state.entries
                .last()
                .task.text,
            state.question,
            state.attached?.name
        )
        val expected = listOf("Make study cards of the folder Work", "half typed", "Budget.txt")
        assertEquals(expected, shown)
    }

    @Test
    fun `a message after a question back, typed or chosen, answers it, the loop working on the request with it`() =
        runTest(testDispatcher) {
            val viewModel = asked()

            ask(viewModel, "the one at home")

            val typed = viewModel.state.value.entries
                .last()

            viewModel.onIntent(ChatIntent.OnFollowUp(typed.id, "Work/Budget 2026"))

            advanceUntilIdle()

            val chosen = viewModel.state.value.entries
                .last()

            assertEquals(
                listOf(
                    "the one at home",
                    "open the budget\n\nAsked back: Which budget?\nThe person answers: the one at home",
                    "open the budget\n\nAsked back: Which budget?\nThe person answers: the one at home\n\n" +
                        "Asked back: Which budget?\nThe person answers: Work/Budget 2026"
                ),
                listOf(typed.question, typed.task.text, chosen.task.text)
            )
        }

    @Test
    fun `another request typed in place of an option is worked on alone`() = runTest(testDispatcher) {
        val viewModel = asked()
        follows = """{"follows":"no"}"""
        ask(viewModel, "which books did I finish this year?")

        assertEquals(
            "which books did I finish this year?",
            viewModel.state.value.entries
                .last()
                .task
                .text
        )
    }

    @Test
    fun `an answer chosen under an older question back answers that question`() = runTest(testDispatcher) {
        val viewModel = asked()
        val older = viewModel.state.value.entries
            .last()
        route = RouteReply.of("talk")
        ask(viewModel, "hello")

        route = ROUTE

        viewModel.onIntent(ChatIntent.OnFollowUp(older.id, "Work/Budget 2026"))

        advanceUntilIdle()

        assertEquals(
            "open the budget\n\nAsked back: Which budget?\nThe person answers: Work/Budget 2026",
            viewModel.state.value.entries
                .last()
                .task
                .text
        )
    }

    @Test
    fun `a greeting the loop hands to the chat's own talk`() = runTest(testDispatcher) {
        route = RouteReply.of("talk")

        val viewModel = asked("hello there")

        val entry = viewModel.state.value.entries
            .last()

        assertEquals(
            listOf<Any?>("Hello.", emptyList<Any>(), TurnOutcome.ANSWERED),
            listOf(entry.answer, entry.moves, entry.outcome)
        )
    }

    @Test
    fun `a note asked to be opened is shown at once, with no card to confirm`() = runTest(testDispatcher) {
        route = RouteReply.of("app")
        call = """{"tool":"open_note","note":"Home/Budget 2026"}"""

        val viewModel = asked()

        val shown = viewModel.effects.first() as ChatEffect.Show

        assertEquals(
            listOf(
                ActionKind.OPEN_NOTE,
                listOf("Home/Budget 2026.md"),
                ActionStatus.FINISHED
            ),
            listOf(
                shown.step.kind,
                shown.step.notes.map { it.value },
                viewModel.state.value.entries
                    .last()
                    .action
                    ?.status
            )
        )
    }

    private object BudgetFile : DocumentReader {
        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> = Outcome.Success(DocumentText("Rent 900"))
    }

    private companion object {
        val ROUTE = RouteReply.of("ask")
        const val FOLLOW_ASKED = "You say whether a person's message"
        const val ASK =
            """{"tool":"ask_user","question":"Which budget?","options":["Home/Budget 2026","Work/Budget 2026"]}"""
    }
}
