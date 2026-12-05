package app.notekea.chat.domain.plan

import app.notekea.chat.data.GhostTextNotesReader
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
}
