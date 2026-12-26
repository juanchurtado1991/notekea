package app.notekea.chat.domain.tools.lookup

import app.notekea.core.notes.data.LuceneWordForms
import app.notekea.core.notes.data.NoteLanguages
import kotlin.test.Test
import kotlin.test.assertEquals

/** The rest of a long note shows a paragraph that writes the task's word with another ending, in any language. */
class LongNoteFormsTest {
    @Test
    fun `a paragraph that writes the plural of the task's word is shown, and one of other words is not`() {
        val rest = "I libri sono nella borsa.\n\nLa macchina è dal meccanico."
        val forms = LuceneWordForms(NoteLanguages("en"))
        val said = LongNote.restOf(rest, "dove ho messo il libro di cucina?", 0, forms)

        assertEquals(
            listOf(true, false),
            listOf("- I libri sono nella borsa." in said, "- La macchina è dal meccanico." in said)
        )
    }
}
