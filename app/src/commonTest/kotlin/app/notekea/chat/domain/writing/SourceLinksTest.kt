package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The links a written note is given open the file they are of: a document's, a name several notes share. */
class SourceLinksTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val compose = ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader())

    private val contract = RelativePath("Docs/Contract.pdf")
    private val plan = RelativePath("Garden/Plan.md")
    private val vault = listOf(contract, plan, RelativePath("Work/Plan.md")).map { entry(it.value) }

    @Test
    fun `a document and a note of a shared name are cited by a link that opens them`() = runTest {
        store.texts[contract] = "Sixty days of notice."
        store.texts[plan] = "Tomatoes by the wall."
        engine.reply = { "- Sixty days [[Docs/Contract.pdf]]\n- Tomatoes [[Garden/Plan]]\n- Nothing [[Plans/Lost]]" }

        val written = compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, listOf(contract, plan), title = "Both"),
            TurnTask("a note of both"),
            VAULT,
            vault
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text

        val asked = engine.generated.first().joinToString { it.text }
        val links = listOf("[[Docs/Contract.pdf]]", "[[Garden/Plan]]")

        assertEquals(
            listOf(listOf(true, true), listOf(true, true), false),
            listOf(links.map { it in asked }, links.map { it in text }, "[[Plans/Lost]]" in text)
        )
    }

    @Test
    fun `the index of a pasted text links a note by its path when another has its name`() = runTest {
        engine.reply = { """{"notes":[{"title":"Plan","text":"Beans."},{"title":"Soil","text":"Clay."}]}""" }

        val written = compose(
            ActionStep(ActionKind.NOTES_FROM_TEXT, folder = RelativePath("Farm")),
            TurnTask("Beans go first. The soil is clay, and it wants compost in the autumn."),
            VAULT,
            vault
        )

        assertEquals(
            "# Farm\n\n- [[Farm/Plan]]\n- [[Soil]]\n",
            (written as Outcome.Success)
                .value.content
                .first()
                .text
        )
    }
}
