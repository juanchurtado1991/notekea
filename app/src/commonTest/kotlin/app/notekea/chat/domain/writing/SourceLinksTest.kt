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

/** The links a written note is given open the file they are of, also when its name is another's too. */
class SourceLinksTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val compose = ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader())

    private val contract = RelativePath("Docs/Contract.pdf")
    private val plan = RelativePath("Garden/Plan.md")
    private val vault = listOf(contract.value, "Old/Contract.pdf", plan.value, "Work/Plan.md").map { entry(it) }

    @Test
    fun `a document and a note whose names others share are cited by their paths`() = runTest {
        store.texts[contract] = "Sixty days of notice."
        store.texts[plan] = "Tomatoes by the wall."
        engine.reply = { "- Sixty days [@1]\n- Tomatoes [@2]\n- Nothing [[Plans/Lost]]" }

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
        val headings = listOf("### [@1] Docs/Contract.pdf\n", "### [@2] Garden/Plan\n")

        assertEquals(
            listOf(listOf(true, true), listOf(true, true), false),
            listOf(headings.map { it in asked }, links.map { it in text }, "[[Plans/Lost]]" in text)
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
