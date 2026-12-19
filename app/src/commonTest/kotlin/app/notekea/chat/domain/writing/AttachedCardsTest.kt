package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A person's report of 2026-12-04: study cards of a note that is a pasted PDF failed, or gave one card, as only the
 * embed's line was read. The chat makes them from the note with the documents it attaches, as it reads it.
 */
class AttachedCardsTest {
    private val store = FakeNoteContentStore()
    private val note = RelativePath(value = "Aero clean Triptico.md")
    private val pdf = RelativePath(value = "attachments/AeroClean.pdf")
    private val studied = mutableListOf<String?>()

    private val composer = ComposeNotesUseCase(
        llmEngine = FakeLlmEngine(),
        noteTextCache = NoteTextCache(contentStore = store),
        notesReader = GhostTextNotesReader(),
        cardMaker = CardMaker { _, _, text ->
            studied += text
            Outcome.Success(value = "Q::A")
        }
    )

    @Test
    fun `cards of a note that attaches a pdf are made from the pdf's text, of a plain note from the note`() =
        runTest {
            store.texts[note] = "![[AeroClean.pdf]]"
            store.texts[pdf] = "Limpieza de fachadas con drones."
            val notes = listOf(entry(path = note.value), entry(path = pdf.value))

            listOf(note, pdf).forEach {
                composer(
                    step = ActionStep(kind = ActionKind.MAKE_CARDS, notes = listOf(it)),
                    request = "make study cards",
                    vaultPath = VAULT,
                    notes = notes
                )
            }

            assertEquals(
                expected = listOf(
                    "## Attached document: AeroClean.pdf\n\nLimpieza de fachadas con drones.",
                    null
                ),
                actual = studied
            )
        }

    // The drop's probe of 2026-12-05: "a note of the attached file, with its study cards" failed, the note not written
    // yet. The cards come from what the turn writes it with: the notes of a text all of them, under their index.
    @Test
    fun `cards of a note the same turn writes are made from its drafts`() = runTest {
        val index = RelativePath(value = "Huerta/Huerta.md")
        val topic = RelativePath(value = "Huerta/Riego.md")

        val drafted = ActionStep(
            kind = ActionKind.NOTES_FROM_TEXT,
            content = listOf(
                NoteDraft(path = index, text = "# Huerta"),
                NoteDraft(path = topic, text = "Riega temprano.")
            )
        )

        composer(
            step = ActionStep(kind = ActionKind.MAKE_CARDS, notes = listOf(index)),
            request = "make study cards",
            vaultPath = VAULT,
            notes = emptyList(),
            earlier = listOf(drafted)
        )

        assertEquals(expected = listOf<String?>("# Huerta\n\nRiega temprano."), actual = studied)
    }

    @Test
    fun `cards of a note the vault has come from the note, not from a draft of the turn at its path`() =
        runTest {
            store.texts[note] = "La renta es de 650 USD."

            val drafted = ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                content = listOf(NoteDraft(path = note, text = "Otro"))
            )

            composer(
                step = ActionStep(kind = ActionKind.MAKE_CARDS, notes = listOf(note)),
                request = "make study cards",
                vaultPath = VAULT,
                notes = listOf(entry(path = note.value)),
                earlier = listOf(drafted)
            )

            assertEquals(expected = listOf<String?>(null), actual = studied)
        }
}
