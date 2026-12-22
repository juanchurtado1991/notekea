package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The one loop works every request of the whole vault (`docs/agent-loop.md`, step 5), and a question back comes with
 * its answers as buttons, the one chosen sent as the next message.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatLoopTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    private var route = ROUTE
    private var call = ASK

    private val notes = listOf(entry("Home/Budget 2026.md"), entry("Work/Budget 2026.md"))

    @BeforeTest
    fun setUp() {
        engine.readiness = Outcome.Success(
            LlmModelInfo()
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> route
                asked.startsWith("You work on a task in the person's notes") -> call
                else -> "Hello."
            }
        }
    }

    private fun TestScope.asked(
        request: String = "open the budget",
        documentReader: DocumentReader? = null
    ): ChatViewModel {
        val viewModel = chatViewModel(
            engine,
            store,
            FakeVectorIndex(),
            FakeTextEmbedder(),
            FakeActionRunner(),
            FakeChatHistoryStore(),
            FakeTextClipboard(),
            documentReader = documentReader
        )

        viewModel.onIntent(ChatIntent.OnNotesChange(notes))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnQuestionChange(request))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        return viewModel
    }

    @Test
    fun `the loop asks back with the answers as buttons, and the one chosen is the next message`() =
        runTest(testDispatcher) {
            val viewModel = asked()

            val asked = viewModel.state.value.entries
                .last()

            viewModel.onIntent(
                ChatIntent.OnFollowUp(
                    asked.id,
                    asked.options.first()
                )
            )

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

    // The code review of the chat's file drop: a file dropped after a question back is a new request, its text with it.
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
        )
    }

    // The code review of PR B: a tree menu's request was taken as the answer to a question back, carried the file
    // dropped, and took the place of what the person was typing.
    @Test
    fun `a request from the window is a new task, alone, and what is typed stays`() = runTest(testDispatcher) {
        val viewModel = asked(documentReader = BudgetFile)
        viewModel.onIntent(ChatIntent.OnFilesDrop(listOf("/home/ana/Budget.txt")))
        viewModel.onIntent(ChatIntent.OnQuestionChange("half typed"))
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnRequest("Make study cards of the folder Work"))
        advanceUntilIdle()
        val state = viewModel.state.value
        val shown = listOf(state.entries.last().task, state.question, state.attached?.name)
        val expected = listOf("Make study cards of the folder Work", "half typed", "Budget.txt")
        assertEquals(expected, shown)
    }

    // A person's report of 2026-12-04: "crea una carpeta", asked for its name, answered "sky", and the chat searched
    // the notes for "sky" as a new request.
    @Test
    fun `a message after a question back, typed or chosen, answers it, the loop working on the request with it`() =
        runTest(testDispatcher) {
            val viewModel = asked()

            viewModel.onIntent(ChatIntent.OnQuestionChange("the one at home"))
            viewModel.onIntent(ChatIntent.OnSend)
            advanceUntilIdle()

            val typed = viewModel.state.value.entries
                .last()

            viewModel.onIntent(
                ChatIntent.OnFollowUp(typed.id, "Work/Budget 2026")
            )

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
                listOf(typed.question, typed.task, chosen.task)
            )
        }

    // The review of 2026-12-19 (P3): an answer chosen under an older turn was asked as answering the newest one.
    @Test
    fun `an answer chosen under an older question back answers that question`() = runTest(testDispatcher) {
        val viewModel = asked()
        val older = viewModel.state.value.entries
            .last()
        route = """{"work":"talk","skill":"none"}"""
        viewModel.onIntent(ChatIntent.OnQuestionChange("hello"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        route = ROUTE

        viewModel.onIntent(
            ChatIntent.OnFollowUp(older.id, "Work/Budget 2026")
        )

        advanceUntilIdle()

        assertEquals(
            "open the budget\n\nAsked back: Which budget?\nThe person answers: Work/Budget 2026",
            viewModel.state.value.entries
                .last()
                .task
        )
    }

    @Test
    fun `a greeting the loop hands to the chat's own talk`() = runTest(testDispatcher) {
        route = """{"work":"talk","skill":"none"}"""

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
        route = """{"work":"app","skill":"none"}"""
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
        const val ROUTE = """{"work":"ask","skill":"none"}"""
        const val ASK =
            """{"tool":"ask_user","question":"Which budget?","options":["Home/Budget 2026","Work/Budget 2026"]}"""
    }
}
