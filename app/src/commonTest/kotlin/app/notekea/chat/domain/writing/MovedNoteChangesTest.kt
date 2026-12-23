package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change of a note moved or renamed before it in the same plan is made from the note where the vault has it now. */
class MovedNoteChangesTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val carded = mutableListOf<Pair<RelativePath, String?>>()

    private val composer = ComposeNotesUseCase(
        engine,
        NoteTextCache(store),
        GhostTextNotesReader(),
        cardMaker = CardMaker { _, note, studied ->
            carded += note to studied
            Outcome.Success("Q::A")
        }
    )

    private val tasks = NoteMetadata.NONE.copy(tasks = listOf(NoteTask(0, 0, "Buy milk", false)))
    private val notes = listOf(entry(GROCERIES.value, metadata = tasks))

    private val move = ActionStep(ActionKind.MOVE, listOf(GROCERIES), target = ARCHIVE)
    private val rename = ActionStep(ActionKind.RENAME, listOf(MOVED), title = "Shopping")

    private suspend fun composed(step: ActionStep, vararg earlier: ActionStep): ActionStep? = composer(
        step,
        TurnTask("tidy it up"),
        VAULT,
        notes,
        earlier.toList()
    ).valueOrNull()

    @Test
    fun `its tasks are the vault's and those the plan added before it moved`() {
        val added = ActionStep(ActionKind.ADD_TASK, listOf(GROCERIES), text = "Buy bread")
        val before = listOf(added, move, rename)
        val texts = TaskMatch.tasksOf(RENAMED, notes, before).map { it.text }
        assertEquals(listOf("Buy milk", "Buy bread"), texts)
    }

    @Test
    fun `it is written again from its text now, at the path the plan leaves it at`() = runTest {
        store.texts[GROCERIES] = "Buy milk."
        engine.reply = { "- Buy milk." }
        val step = composed(ActionStep(ActionKind.REWRITE_NOTE, listOf(RENAMED), text = "as a list"), move, rename)
        assertEquals(listOf(NoteDraft(RENAMED, "- Buy milk.\n")), step?.content)
    }

    @Test
    fun `a line added to its list goes on with its numbers, those the plan added before it moved too`() = runTest {
        store.texts[GROCERIES] = "1. Milk\n2. Bread"
        val added = ActionStep(ActionKind.APPEND_TEXT, listOf(GROCERIES), text = "3. Eggs")
        val step = composed(ActionStep(ActionKind.APPEND_TEXT, listOf(MOVED), text = "Rice"), added, move)
        assertEquals("4. Rice", step?.text)
    }

    @Test
    fun `its cards are made from the note where it is, and a new note's from its draft wherever it moves`() = runTest {
        val draft = NoteDraft(RelativePath("Plan.md"), "The plan.")
        val made = ActionStep(ActionKind.CREATE_NOTE, content = listOf(draft))
        val madeMove = ActionStep(ActionKind.MOVE, listOf(draft.path), target = ARCHIVE)
        composed(ActionStep(ActionKind.MAKE_CARDS, listOf(MOVED)), move)
        composed(ActionStep(ActionKind.MAKE_CARDS, listOf(RelativePath("Archive/Plan.md"))), made, madeMove)
        assertEquals(listOf(GROCERIES to null, draft.path to draft.text), carded)
    }

    // "Move Ideas to Archive, make a new Ideas": a step after both finds the new one, whatever the vault has there now.
    @Test
    fun `where the plan makes a note in the place of one it took away, the old one is not read`() = runTest {
        store.texts[GROCERIES] = "1. Milk"
        val fresh = ActionStep(ActionKind.CREATE_NOTE, content = listOf(NoteDraft(GROCERIES, "New.")))
        val templated = ActionStep(ActionKind.CREATE_NOTE, title = "Groceries", template = RelativePath("T.md"))
        val trash = ActionStep(ActionKind.TRASH, listOf(GROCERIES))
        val cards = ActionStep(ActionKind.MAKE_CARDS, listOf(GROCERIES))
        val rewrite = ActionStep(ActionKind.REWRITE_NOTE, listOf(GROCERIES), text = "as a list")
        val line = ActionStep(ActionKind.APPEND_TEXT, listOf(GROCERIES), text = "Rice")

        composed(cards, move, fresh)
        composed(cards, trash, fresh)
        val unwritten = composed(cards, move, templated)
        val rewritten = composed(rewrite, move, fresh)

        assertEquals(
            listOf(listOf(GROCERIES to "New.", GROCERIES to "New."), null, null, "Rice", emptyList<NoteTask>()),
            listOf(
                carded,
                unwritten,
                rewritten,
                composed(line, move, fresh)?.text,
                TaskMatch.tasksOf(GROCERIES, notes, listOf(move, fresh))
            )
        )
    }

    @Test
    fun `a note written from it reads it, and cites it by its new name`() = runTest {
        store.texts[GROCERIES] = "Buy milk at the corner shop."
        engine.reply = { "Milk is bought at the corner shop [[Shopping]]." }

        val step = composed(
            ActionStep(ActionKind.WRITE_FROM_NOTES, listOf(RENAMED), title = "Where to buy", text = "where to buy"),
            move,
            rename
        )

        assertEquals(
            listOf(true, true),
            listOf(
                engine.generated.any { asked -> asked.any { "corner shop" in it.text } },
                "[[Shopping]]" in step
                    ?.content
                    ?.single()
                    ?.text
                    .orEmpty()
            )
        )
    }

    private companion object {
        val GROCERIES = RelativePath("Groceries.md")
        val ARCHIVE = RelativePath("Archive")
        val MOVED = RelativePath("Archive/Groceries.md")
        val RENAMED = RelativePath("Archive/Shopping.md")
    }
}
