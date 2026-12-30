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

class AttachedCardsTest {
    private val store = FakeNoteContentStore()
    private val note = RelativePath("Aero clean Triptico.md")
    private val pdf = RelativePath("attachments/AeroClean.pdf")
    private val studied = mutableListOf<String?>()

    private val composer = ComposeNotesUseCase(
        FakeLlmEngine(),
        NoteTextCache(store),
        GhostTextNotesReader(),
        GhostModelJson(),
        cardMaker = CardMaker { _, _, text ->
            studied += text
            Outcome.Success("Q::A")
        }
    )

    @Test
    fun `cards of a note that attaches a pdf are made from the pdf's text, of a plain note from the note`() = runTest {
        store.texts[note] = "![[AeroClean.pdf]]"
        store.texts[pdf] = "Limpieza de fachadas con drones."
        val notes = listOf(entry(note.value), entry(pdf.value))

        listOf(note, pdf).forEach {
            composer(
                ActionStep(ActionKind.MAKE_CARDS, listOf(it)),
                TurnTask("make study cards"),
                VAULT,
                notes
            )
        }

        assertEquals(listOf("## Attached document: AeroClean.pdf\n\nLimpieza de fachadas con drones.", null), studied)
    }

    @Test
    fun `cards of a note the same turn writes are made from its drafts`() = runTest {
        val index = RelativePath("Huerta/Huerta.md")
        val topic = RelativePath("Huerta/Riego.md")

        val drafted = ActionStep(
            ActionKind.NOTES_FROM_TEXT,
            content = listOf(NoteDraft(index, "# Huerta"), NoteDraft(topic, "Riega temprano."))
        )

        composer(
            ActionStep(ActionKind.MAKE_CARDS, listOf(index)),
            TurnTask("make study cards"),
            VAULT,
            emptyList(),
            listOf(drafted)
        )

        assertEquals(listOf<String?>("# Huerta\n\nRiega temprano."), studied)
    }

    @Test
    fun `cards of a note the vault has come from the note, not from a draft of the turn at its path`() = runTest {
        store.texts[note] = "La renta es de 650 USD."

        val drafted = ActionStep(ActionKind.WRITE_FROM_NOTES, content = listOf(NoteDraft(note, "Otro")))

        composer(
            ActionStep(ActionKind.MAKE_CARDS, listOf(note)),
            TurnTask("make study cards"),
            VAULT,
            listOf(entry(note.value)),
            listOf(drafted)
        )

        assertEquals(listOf<String?>(null), studied)
    }
}
