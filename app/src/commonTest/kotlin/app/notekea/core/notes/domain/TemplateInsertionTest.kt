package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.templates.TemplateInsertion
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where a template goes in a note: over the selection, or over a note with no text yet. */
class TemplateInsertionTest {
    private val insertion = TemplateInsertion()
    private val template = NoteDocument.fromText("---\ntags: meeting\n---\n# Sync\n- [ ] \n")

    @Test
    fun `the template replaces the selection, the cursor after it, and its properties join the note's`() {
        val note = NoteDocument.fromText("---\nstatus: draft\n---\nIntro\nold text\n")

        val result = insertion.insert(
            note,
            6,
            14,
            template
        )

        assertEquals(
            TemplateInsertion.Result(
                "---\nstatus: draft\ntags: meeting\n---\n",
                TextEdit(
                    6,
                    14,
                    "# Sync\n- [ ] \n",
                    20,
                    20
                )
            ),
            result
        )
    }

    @Test
    fun `a note with only blank lines becomes the template whole, wherever the cursor is`() {
        val note = NoteDocument.fromText("\n\n  \n")

        val result = insertion.insert(
            note,
            2,
            2,
            template
        )

        assertEquals(
            TextEdit(
                start = 0,
                end = 5,
                replacement = "# Sync\n- [ ] \n",
                selectionStart = 14,
                selectionEnd = 14
            ) to "---\ntags: meeting\n---\n",
            result.edit to result.header
        )
    }

    // The code review of 2026-12-11: a note with a byte order mark and no frontmatter lost the mark, and took the
    // template's line breaks instead of its own.
    @Test
    fun `a note with a byte order mark and no frontmatter keeps the mark and its own line breaks`() {
        val note = NoteDocument.fromText("\uFEFFHello\r\nWorld\r\n")

        val result = insertion.insert(
            note,
            0,
            0,
            template
        )

        assertEquals("\uFEFF---\r\ntags: meeting\r\n---\r\n", result.header)
    }

    @Test
    fun `a template with mixed line breaks goes in with the note's own`() {
        val note = NoteDocument.fromText("Hello\r\nWorld\r\n")
        val mixed = NoteDocument.fromText("# Sync\r\n- [ ] \n")

        val edit = insertion.insert(note, 7, 7, mixed).edit
        val saved = note.copy(body = note.body.replaceRange(edit.start, edit.end, edit.replacement)).toText()

        assertEquals(
            "Hello\r\nW# Sync\r\n- [ ] \r\norld\r\n" to 7 + "# Sync\n- [ ] \n".length,
            saved to edit.selectionStart
        )
    }
}
