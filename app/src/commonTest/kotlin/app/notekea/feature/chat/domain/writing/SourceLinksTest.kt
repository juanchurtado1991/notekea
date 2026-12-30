package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SourceLinksTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val compose = ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader(), GhostModelJson())

    private val contract = RelativePath("Docs/Contract.pdf")
    private val plan = RelativePath("Garden/Plan.md")
    private val vault = listOf(contract.value, "Old/Contract.pdf", plan.value, "Work/Plan.md").map { entry(it) }

    @Test
    fun `a document and a note whose names others share are cited by their paths`() = runTest {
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
    fun `a document named beside a note that attaches another of its name is read too`() = runTest {
        val old = RelativePath("Old/Contract.pdf")
        store.texts[contract] = "Sixty days of notice."
        store.texts[old] = "Thirty days of notice."
        store.texts[plan] = "It attaches ![[Docs/Contract.pdf]]."
        engine.reply = { "- Sixty days, and thirty" }

        compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, listOf(plan, contract, old), title = "Both"),
            TurnTask("a note of all"),
            VAULT,
            vault
        )

        val asked = engine.generated.first().joinToString { it.text }

        assertEquals(
            listOf(1, 1),
            listOf("Sixty days of notice.", "Thirty days of notice.").map { asked.split(it).size - 1 }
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
