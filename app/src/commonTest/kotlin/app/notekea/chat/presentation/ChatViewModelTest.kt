package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelTier
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The chat panel over the real answer, with fakes of the index, the models and the history. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private val clipboard = FakeTextClipboard()
    private val history = FakeChatHistoryStore()
    private val notes = mutableListOf<NoteEntry>()

    @BeforeTest
    fun setUp() {
        engine.scoreOf = { _, _ -> 1f }
    }

    @Test
    fun `a question is answered with its sources, kept in the history, and the field empties`() = runTest(
        testDispatcher
    ) {
        indexed(AREPAS, AREPAS_BODY)

        looked("dough", "Arepas", DOUGH)

        val viewModel = started()

        viewModel.onIntent(ChatIntent.OnQuestionChange("What goes in the dough?"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        val entry = viewModel.state.value.entries
            .single()

        assertEquals(
            listOf(TurnOutcome.ANSWERED, DOUGH, AREPAS, ""),
            listOf(
                entry.outcome,
                entry.answer,
                entry.sources.single().note,
                viewModel.state.value.question
            )
        )

        assertEquals(
            "What goes in the dough?",
            history.turns
                .getValue(VAULT)
                .single()
                .question
        )
    }

    @Test
    fun `Copy chat puts each question, its answer and the passages it read on the clipboard`() = runTest(
        testDispatcher
    ) {
        indexed(AREPAS, AREPAS_BODY)

        looked("dough", "Arepas", DOUGH)

        val viewModel = started()

        viewModel.onIntent(ChatIntent.OnQuestionChange("What goes in the dough?"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnCopyChat)

        val copied = clipboard.copied.single()

        assertEquals(
            listOf(true, true, true),
            listOf(
                "## What goes in the dough?" in copied,
                DOUGH in copied,
                "[1] Recipes/Arepas.md: $AREPAS_BODY" in copied
            )
        )
    }

    @Test
    fun `without a model the chat cannot send, offers the settings, and looks again when shown`() = runTest(
        testDispatcher
    ) {
        engine.readiness = Outcome.Failure(LlmError.NoModel)
        val viewModel = started()
        viewModel.onIntent(ChatIntent.OnQuestionChange("Hi"))
        advanceUntilIdle()

        assertEquals(
            ModelReadiness.NO_MODEL to false,
            viewModel.state.value.model to viewModel.state.value.canSend
        )

        viewModel.onIntent(ChatIntent.OnModelSettingsOpen)

        assertEquals(
            ChatEffect.OpenModelSettings,
            viewModel.effects.first()
        )

        engine.readiness = Outcome.Success(LlmModelInfo(ModelTier.COMPACT))
        viewModel.onIntent(ChatIntent.OnShown)
        advanceUntilIdle()

        assertEquals(
            ModelReadiness.READY to ModelTier.COMPACT,
            viewModel.state.value.model to viewModel.state.value.tier
        )
    }

    @Test
    fun `This note asks only the open note, and a citation opens its passage`() = runTest(testDispatcher) {
        indexed(AREPAS, AREPAS_BODY)

        indexed(BEANS, BEANS_BODY)

        looked(
            "flour",
            "Black beans",
            "The Black beans note says to soak them overnight [1]."
        )

        val viewModel = started()

        viewModel.onIntent(ChatIntent.OnActiveNoteChange(BEANS))
        viewModel.onIntent(ChatIntent.OnScopeSelect(ChatScope.NOTE))
        viewModel.onIntent(ChatIntent.OnQuestionChange("flour beans"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        val entry = viewModel.state.value.entries
            .single()

        assertEquals(
            listOf(BEANS) to "Black beans",
            entry.sources.map { it.note } to entry.scopeName
        )

        // The search of the note's turn sees only the open note: no prompt holds the arepas' corn.
        assertFalse(
            engine.generated.any { messages ->
                messages.any {
                    "corn" in it.text
                }
            }
        )

        viewModel.onIntent(ChatIntent.OnSourceClick(entry.sources.single()))

        assertEquals(
            ChatEffect.Reveal(BEANS, BEANS_BODY.indices),
            viewModel.effects.first()
        )
    }

    @Test
    fun `a failing model shows on the question and on the chat, and Retry asks again`() = runTest(testDispatcher) {
        indexed(AREPAS, AREPAS_BODY)

        val viewModel = started()
        engine.failure = LlmError.EngineFailed

        viewModel.onIntent(ChatIntent.OnQuestionChange("Flour?"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        val failed = viewModel.state.value.entries
            .single()

        assertEquals(
            TurnOutcome.FAILED to ModelReadiness.FAILED,
            failed.outcome to viewModel.state.value.model
        )

        engine.failure = null

        engine.reply = { messages ->
            val isRoute = messages.first().text.startsWith(ROUTER)
            if (isRoute) TALK else "Corn flour [1]."
        }

        viewModel.onIntent(ChatIntent.OnRetry(failed.id))
        advanceUntilIdle()

        assertEquals(
            listOf(TurnOutcome.ANSWERED),
            viewModel.state.value.entries
                .map { it.outcome }
        )
    }

    @Test
    fun `the history comes back when the chat opens, and Clear history empties it`() = runTest(testDispatcher) {
        history.turns[VAULT] = listOf(
            ChatTurn(
                "Old question",
                ChatScope.VAULT,
                TurnOutcome.NOT_FOUND,
                "",
                emptyList(),
                null
            )
        )

        val viewModel = started()

        assertEquals(
            listOf("Old question"),
            viewModel.state.value.entries
                .map { it.question }
        )

        viewModel.onIntent(ChatIntent.OnClearHistory)
        advanceUntilIdle()

        assertTrue(
            viewModel.state.value.entries
                .isEmpty() && VAULT !in history.turns
        )
    }

    @Test
    fun `a request to write is proposed on a card, done with Do it and taken back with Undo`() = runTest(
        testDispatcher
    ) {
        val calls = ArrayDeque(listOf(CREATE, PROPOSE))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER) -> WRITE
                asked.startsWith(CALLS) -> calls.removeFirst()
                else -> "A short note."
            }
        }

        val viewModel = started()

        viewModel.onIntent(ChatIntent.OnQuestionChange("create a note Groceries"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        val proposed = viewModel.state.value.entries
            .last()

        val step = proposed.action?.steps?.single()

        viewModel.onIntent(ChatIntent.OnActionConfirm(proposed.id))
        advanceUntilIdle()

        val done = viewModel.state.value.entries
            .last()
            .action
            ?.status

        viewModel.onIntent(ChatIntent.OnActionUndo(proposed.id))
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(
                ActionStatus.PROPOSED,
                "Groceries",
                ActionStatus.DONE,
                ActionStatus.UNDONE,
                1
            ),
            listOf(
                proposed.action?.status,
                step?.title,
                done,
                viewModel.state.value.entries
                    .last()
                    .action
                    ?.status,
                runner.undone.size
            )
        )
    }

    // The loop of a question: routed as one, a search for [query], the [note] it found read, then the [answer],
    // which is also the one written.
    private fun looked(query: String, note: String, answer: String) {
        val calls = ArrayDeque(
            listOf(
                """{"tool":"search","query":"$query"}""",
                """{"tool":"read","note":"$note"}""",
                """{"tool":"answer","text":"$answer"}"""
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER) -> ASK
                asked.startsWith(CALLS) -> calls.removeFirst()
                else -> answer
            }
        }
    }

    private fun TestScope.started(): ChatViewModel {
        val viewModel = chatViewModel(
            engine,
            store,
            index,
            embedder,
            runner,
            history,
            clipboard
        )

        viewModel.onIntent(ChatIntent.OnNotesChange(notes))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()

        return viewModel
    }

    private suspend fun indexed(path: RelativePath, body: String) {
        store.texts[path] = body
        notes += entry(path.value)
        val chunk = NoteChunk(path, 0, emptyList(), body.indices, body, 8)
        val vector = (embedder.embed(texts = listOf(body)) as Outcome.Success).value.single()
        index.put(VAULT, path, listOf(chunk), listOf(vector))
    }

    private companion object {
        const val ROUTER = "You say how a request"
        const val CALLS = "You work on a task in the person's notes"
        const val TALK = """{"work":"talk","skill":"none"}"""
        const val ASK = """{"work":"ask","skill":"none"}"""
        const val DOUGH = "The Arepas note says corn flour and warm water [1]."
        const val WRITE = """{"work":"write","skill":"none"}"""
        const val CREATE = """{"tool":"create_note","title":"Groceries"}"""
        const val PROPOSE = """{"tool":"propose","summary":"A note Groceries."}"""
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val BEANS = RelativePath("Recipes/Black beans.md")
        const val AREPAS_BODY = "Mix corn flour with warm water and salt."
        const val BEANS_BODY = "Soak the beans overnight, then cook them with flour of plantain."
    }
}
