package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note is read with the documents it attaches, however their names are written in its links. */
class AttachedTextsTest {
    // Only "%20" was decoded: a document with an accent in its name was said to be missing (2026-12-21).
    @Test
    fun `a document linked by an encoded name with accents is read`() = runTest {
        val store = FakeNoteContentStore()
        val note = entry("Trabajo/Contratos.md")
        val document = entry("Trabajo/Garantía del año.pdf")

        store.texts[note.file.path] = "Ver [el contrato](Garant%C3%ADa%20del%20a%C3%B1o.pdf)."
        store.texts[RelativePath("Trabajo/Garantía del año.pdf")] = "Cubre dos años."

        val read = AttachedTexts(NoteTextCache(store)).of(VAULT, note, listOf(note, document))

        assertEquals(
            listOf(listOf("Garantía del año.pdf"), emptyList()),
            listOf(read.attached, read.unread)
        )
    }

    @Test
    fun `a document whose name writes its accents apart is read, and is not said to be missing`() = runTest {
        val store = FakeNoteContentStore()
        val note = entry("Contratos.md")
        val document = entry("Trabajo/Garanti\u0301a.pdf")
        store.texts[note.file.path] = "Ver ![[Garant\u00EDa.pdf]]."
        store.texts[document.file.path] = "Cubre dos a\u00F1os."

        val read = AttachedTexts(NoteTextCache(store)).of(VAULT, note, listOf(note, document))

        assertEquals(
            listOf(listOf("Garanti\u0301a.pdf"), emptyList()),
            listOf(read.attached, read.unread)
        )
    }
}
