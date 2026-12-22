package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteEditingUseCasesTest {
    private val store = FakeNoteContentStore()
    private val saveNote = SaveNoteUseCase(store)

    @Test
    fun `saving writes the header untouched and returns the text written`() = runTest {
        store.texts[NOTE] = ORIGINAL
        val document = NoteDocument.fromText(text = ORIGINAL).copy(body = "# Arepas reina\n")

        val saved = saveNote(
            VAULT,
            NOTE,
            document,
            ORIGINAL
        )

        assertEquals(
            Outcome.Success("---\ntags: [recipe]\n---\n# Arepas reina\n"),
            saved
        )

        assertEquals(
            "---\ntags: [recipe]\n---\n# Arepas reina\n",
            store.texts.getValue(NOTE)
        )
    }

    @Test
    fun `a note changed elsewhere is never overwritten without being asked`() = runTest {
        store.texts[NOTE] = "Edited in another app"
        val document = NoteDocument.fromText(text = ORIGINAL).copy(body = "Mine")

        val refused = saveNote(
            VAULT,
            NOTE,
            document,
            ORIGINAL
        )

        val kept = saveNote(
            VAULT,
            NOTE,
            document,
            "Edited in another app"
        )

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.ChangedOnDisk(NOTE.value)),
                Outcome.Success("---\ntags: [recipe]\n---\nMine")
            ),
            listOf(refused, kept)
        )
    }

    @Test
    fun `a save never brings back a note that was moved or deleted meanwhile`() = runTest {
        val document = NoteDocument.fromText(ORIGINAL)

        val saved = saveNote(
            VAULT,
            NOTE,
            document,
            ORIGINAL
        )

        assertEquals(
            Outcome.Failure(NotesError.EntryMissing(NOTE.value)),
            saved
        )

        assertEquals(
            null,
            store.texts[NOTE]
        )
    }

    @Test
    fun `a deleted note can be written again, and a refused write is reported`() = runTest {
        val document = NoteDocument.fromText(ORIGINAL)

        val restored = saveNote(
            VAULT,
            NOTE,
            document,
            null
        )

        store.refused += NOTE

        val refused = saveNote(
            VAULT,
            NOTE,
            document,
            ORIGINAL
        )

        assertEquals(
            listOf(
                Outcome.Success(ORIGINAL),
                Outcome.Failure(NotesError.OperationFailed(NOTE.value))
            ),
            listOf(restored, refused)
        )
    }

    @Test
    fun `a note that cannot be read is neither opened nor replaced by a save`() = runTest {
        store.texts[NOTE] = ORIGINAL
        store.unreadable += NOTE
        val failure = Outcome.Failure(NotesError.Unreadable(NOTE.value))

        val document = NoteDocument.fromText("Edited")

        val saved = saveNote(
            VAULT,
            NOTE,
            document,
            ORIGINAL
        )

        assertEquals(
            Triple<Any, Any, Any>(failure, failure, ORIGINAL),
            Triple(
                store.readText(VAULT, NOTE),
                saved,
                store.texts.getValue(NOTE)
            )
        )
    }

    companion object {
        private const val ORIGINAL = "---\ntags: [recipe]\n---\n# Arepas\n"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
