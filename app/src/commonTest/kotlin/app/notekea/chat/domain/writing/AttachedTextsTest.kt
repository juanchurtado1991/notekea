package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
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
            listOf(listOf(document.file.path), emptyList<String>()),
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
            listOf(listOf(document.file.path), emptyList<String>()),
            listOf(read.attached, read.unread)
        )
    }

    @Test
    fun `a document named by its folder is that one, never another of its name`() = runTest {
        val store = FakeNoteContentStore()
        val note = entry("Contracts.md")
        val other = entry("Other/lease.pdf")
        val named = entry("Home/lease.pdf")
        store.texts[other.file.path] = "The office."
        store.texts[named.file.path] = "The flat."

        suspend fun readWith(text: String, vararg documents: NoteEntry): List<Any> {
            store.texts[note.file.path] = text
            val read = AttachedTexts(NoteTextCache(store)).of(VAULT, note, listOf(note, *documents))
            return listOf("The flat." in read.text, "The office." in read.text, read.unread)
        }

        assertEquals(
            listOf(
                listOf(true, false, emptyList<String>()),
                listOf(false, false, listOf("lease.pdf")),
                listOf(false, false, listOf("lease.pdf"))
            ),
            listOf(
                readWith("The flat: ![[Home/lease.pdf]]", other, named),
                readWith("The flat: ![[Home/lease.pdf]]", other),
                readWith("The lease: ![[lease.pdf]]", other, named)
            )
        )
    }

    @Test
    fun `of two documents of a name, a bare one is the one beside the note`() = runTest {
        val store = FakeNoteContentStore()
        val note = entry("Home/Contracts.md")
        val other = entry("A/lease.pdf")
        val beside = entry("Home/lease.pdf")
        store.texts[note.file.path] = "The lease: ![[lease.pdf]]"
        store.texts[other.file.path] = "The office."
        store.texts[beside.file.path] = "The flat."

        val read = AttachedTexts(NoteTextCache(store)).of(VAULT, note, listOf(note, other, beside))

        assertEquals(
            listOf(true, false),
            listOf("The flat." in read.text, "The office." in read.text)
        )
    }

    @Test
    fun `the one beside the note is found also when its name writes its accents apart`() = runTest {
        val store = FakeNoteContentStore()
        val note = entry("Casa/Contratos.md")
        val other = entry("A/Garant\u00EDa.pdf")
        val beside = entry("Casa/Garanti\u0301a.pdf")
        store.texts[note.file.path] = "Ver ![[Garant\u00EDa.pdf]]"
        store.texts[other.file.path] = "La oficina."
        store.texts[beside.file.path] = "El piso."

        val read = AttachedTexts(NoteTextCache(store)).of(VAULT, note, listOf(note, other, beside))

        assertEquals(
            listOf(true, false),
            listOf("El piso." in read.text, "La oficina." in read.text)
        )
    }

    // A bare Markdown link names the file at the root, where an embed shows the attachments folder's.
    @Test
    fun `of two documents of a name, a Markdown link reads the root's and an embed neither`() = runTest {
        val store = FakeNoteContentStore()
        val note = entry("Home/Contracts.md")
        val root = entry("lease.pdf")
        val attached = entry("attachments/lease.pdf")
        store.texts[root.file.path] = "The flat."
        store.texts[attached.file.path] = "The office."

        val read = listOf("[x](lease.pdf)", "![](lease.pdf)").map { link ->
            store.texts[note.file.path] = "The lease: $link"
            val text = AttachedTexts(NoteTextCache(store)).of(VAULT, note, listOf(note, root, attached))
            listOf("The flat." in text.text, "The office." in text.text, text.unread)
        }

        assertEquals(
            listOf(
                listOf(true, false, emptyList<String>()),
                listOf(false, false, listOf("lease.pdf"))
            ),
            read
        )
    }
}
