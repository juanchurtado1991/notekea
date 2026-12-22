package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.FindTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat shows a loop's answer as the planner's answers were shown (`docs/agent-loop.md`, "Step 6, finished"): the
 * notes it found as a table under the answer, and a note it read whole, among its sources, opened by a click.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatLoopEndsTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private val arepas = RelativePath("Recipes/Arepas.md")

    private val table = FoundNotes(listOf("Note"), listOf(FoundRow(arepas)))

    private val archived = RelativePath("Archive/Old menu.md")

    private fun TestScope.asked(
        tool: String,
        question: String,
        work: String = "ask",
        isOfNote: Boolean = false
    ): ChatViewModelAsked {
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> """{"work":"$work","skill":"none"}"""
                asked.startsWith(CALLS) && calls++ == 0 -> tool
                asked.startsWith(CALLS) -> """{"tool":"answer","text":"Arepas."}"""
                asked.startsWith("Write the answer") -> ANSWER
                else -> ""
            }
        }

        val cache = NoteTextCache(store)

        val viewModel = chatViewModel(
            engine,
            store,
            FakeVectorIndex(),
            FakeTextEmbedder(),
            runner,
            FakeChatHistoryStore(),
            FakeTextClipboard(),
            toolsets = Toolsets(
                mapOf(
                    WorkKind.ASK to listOf(
                        FindTool(runner),
                        ReadTool(cache),
                        AnswerTool()
                    )
                )
            )
        )

        val notes = listOf(entry(arepas.value), entry(archived.value))

        viewModel.onIntent(ChatIntent.OnNotesChange(notes))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))

        if (isOfNote) {
            viewModel.onIntent(ChatIntent.OnActiveNoteChange(arepas))
            viewModel.onIntent(ChatIntent.OnScopeSelect(ChatScope.NOTE))
        }

        advanceUntilIdle()

        viewModel.onIntent(ChatIntent.OnQuestionChange(question))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()

        return ChatViewModelAsked(viewModel)
    }

    @Test
    fun `the notes a turn found show as a table under its answer`() = runTest(testDispatcher) {
        runner.found = table

        val entry = asked(
            """{"tool":"find","query":"recipes with corn"}""",
            "which recipes use corn?"
        ).entry

        assertEquals(
            listOf<Any?>(ANSWER, listOf(table)),
            listOf(entry.answer, entry.action?.found)
        )
    }

    @Test
    fun `a note the answer read whole is a source that opens the note`() = runTest(testDispatcher) {
        store.texts[arepas] = "Mix 2½ cups of warm water with the flour."

        val asked = asked(
            """{"tool":"read","note":"Arepas"}""",
            "how much water do the arepas take?"
        )

        asked.viewModel.onIntent(
            ChatIntent.OnSourceClick(
                asked.entry.sources.single()
            )
        )

        assertEquals(
            ChatEffect.Open(arepas),
            asked.viewModel.effects.first()
        )
    }

    @Test
    fun `a question of one note still tells the model the vault's folders`() = runTest(testDispatcher) {
        asked(
            """{"tool":"read","note":"Arepas"}""",
            "move it to the archive",
            isOfNote = true
        )

        val told = engine.generated.flatten().filter {
            "Archive" in it.text
        }

        assertEquals(
            true,
            told.isNotEmpty()
        )
    }

    @Test
    fun `talk asked of one note reads it`() = runTest(testDispatcher) {
        store.texts[arepas] = "Corn flour, warm water and salt."

        asked("", "what do you think of it?", "talk", true)

        assertEquals(
            true,
            engine.generated.last().any {
                "Corn flour" in it.text
            }
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ANSWER = "The Arepas note is the one."
    }
}

// The chat after one question, with that question's entry.
private class ChatViewModelAsked(val viewModel: ChatViewModel) {
    val entry get() = viewModel.state.value.entries
        .single()
}
