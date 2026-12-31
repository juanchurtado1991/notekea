package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class LongNoteTest {
    private val store = FakeNoteContentStore()
    private val path = RelativePath("Contracts/Service agreement.md")

    private val read = ReadTool(NoteTextCache(store))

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
    fun `where the paragraphs chosen do not all fit, the one with the rarest words is given, however late it is`() {
        val prices = (1..4).map { "The price, talk $it. ${"So. ".repeat(150)}".trim() }
        val rest = (prices + "The price of the tent, talk 5.").joinToString("\n\n")
        val said = LongNote.restOf(rest, "what is the price of the tent?", 0)

        assertEquals(
            listOf(1, 2, 3, 5),
            Regex("talk (\\d+)").findAll(said).map { it.groupValues[1].toInt() }.toList()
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
}
