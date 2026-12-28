package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A long note read whole shows, after its first part, the headings of the rest and the paragraphs that write the task's
 * words.
 */
class LongNoteTest {
    private val store = FakeNoteContentStore()
    private val path = RelativePath("Contracts/Service agreement.md")

    private val read = ReadTool(
        NoteTextCache(store)
    )

    @Test
    fun `the rest of a long note is named by its headings, with the paragraphs the task asks about`() = runTest {
        val filler = "The parties agree to the terms of this agreement in good faith. ".repeat(50)

        store.texts[path] = "# Service agreement\n\n## 1. Fees\n\n$filler\n\n## 9. Data\n\n" +
            "The Client owns the data. The Provider returns it within 15 days of the end.\n\n" +
            "## 10. Notices\n\nNotices are sent by post."

        val said = replyOf(
            read,
            ToolContext(
                VAULT,
                listOf(entry(path.value)),
                TurnTask("who owns the data in the service agreement?"),
                null
            ),
            ReadTool.NOTE to "Service agreement"
        )

        assertEquals(
            listOf(true, true, false),
            listOf(
                "The rest is under these headings: 1. Fees, 9. Data, 10. Notices." in said,
                "- The Client owns the data. The Provider returns it within 15 days of the end." in said,
                "- Notices are sent by post." in said
            )
        )
    }

    @Test
    fun `an accent the task leaves out is no matter, and one it writes tells words apart`() {
        val rest = "La garantía cubre dos años.\n\nEn cuanto llegue se avisa.\n\nEl envío es gratis."

        assertEquals(
            listOf(true, false),
            listOf(
                "- La garantía cubre dos años.\n" in LongNote.restOf(rest, "que dice la garantia?", 0),
                "- En cuanto llegue se avisa." in LongNote.restOf(rest, "¿cuánto cubre la garantía?", 0)
            )
        )
    }

    @Test
    fun `a paragraph that writes the task's word without its ending is shown, in any language`() {
        val rest = "Die Rechnung kam am Montag.\n\nLa reunión es el lunes.\n\nThe garden is dry."

        assertEquals(
            listOf(true, true, false),
            listOf(
                "- Die Rechnung kam am Montag." in LongNote.restOf(rest, "wo sind die Rechnungen?", 0),
                "- La reunión es el lunes." in LongNote.restOf(rest, "¿cuándo son las reuniones?", 0),
                "- The garden is dry." in LongNote.restOf(rest, "wo sind die Rechnungen?", 0)
            )
        )
    }
}
