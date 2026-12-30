package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class TallyFiguresTest {
    private val note = RelativePath("Ausgaben.md")

    private suspend fun tallied(text: String, items: List<String>, how: String = "sum"): List<String> =
        resultOf(text, items, how).forModel.lines()

    private suspend fun resultOf(text: String, items: List<String>, how: String = "sum"): ToolResult {
        val store = FakeNoteContentStore()
        store.texts[note] = text

        return TallyTool(NoteTextCache(store)).run(
            ToolCall(TallyTool.NAME, mapOf(TallyTool.HOW to how, TallyTool.ITEMS to items.joinToString("\n"))),
            ToolContext(VAULT, listOf(entry(note.value)), TurnTask("wie viel ist das?"), null)
        )
    }

    @Test
    fun `a negative amount takes away, whether the item writes its minus or not`() = runTest {
        val text = "Brot: 38\nRabatt: -45"

        assertEquals(
            listOf("tally sum of 2: -7", "tally sum of 2: -7"),
            listOf("-45 | Rabatt", "45 | Rabatt").map { tallied(text, listOf("38 | Brot", it)).first() }
        )
    }

    @Test
    fun `a figure is worth what its note's others show, however the item writes it`() = runTest {
        val text = "Mehl: 1.250 kg\nSalz: 0.5 kg"

        assertEquals(
            listOf("tally sum of 2: 1.75", "tally sum of 2: 1.75"),
            listOf("1.250 | Mehl", "1.25 | Mehl").map { tallied(text, listOf(it, "0.5 | Salz")).first() }
        )
    }

    @Test
    fun `a figure whose mark nothing in its note explains is worked with, and said how it was read`() = runTest {
        val texts = listOf("Dach: 1.250\nBad: 300", "Dach: 1.250\nBad: 300,50")
        val items = listOf("1.250 | Dach", "300 | Bad")

        assertEquals(
            listOf(listOf("1.250 = 1250"), emptyList(), emptyList()),
            listOf(
                resultOf(texts[0], items).assumed,
                resultOf(texts[1], listOf(items[0], "300,50 | Bad")).assumed,
                resultOf(texts[0], items, "count").assumed
            )
        )
    }

    @Test
    fun `the digit of a unit is no amount beside the one it measures`() = runTest {
        val text = "Küche: 12 m2\nBad: 6 m2"
        assertEquals("tally sum of 2: 18", tallied(text, listOf("12 m2 | Küche: 12 m2", "Bad: 6 m2")).first())
    }

    @Test
    fun `figures of two currencies make no sum, and are still counted`() = runTest {
        val items = listOf("30 | Hotel", "40 | Taxi")
        val text = "Hotel: 30 €\nTaxi: $40"

        assertEquals(
            listOf("tally: not worked out, the figures are in €, $. Tally each apart.", "tally count of 2: 2"),
            listOf(tallied(text, items).first(), tallied(text, items, "count").first())
        )
    }

    @Test
    fun `a price written once counts each time it is named, and two lines alike count both`() = runTest {
        val text = "Frühbucher: 50 €\n- Ana, bezahlt\n- Uwe, bezahlt"
        val paid = listOf("50 | Frühbucher, Ana", "50 | Frühbucher, Uwe")
        val hours = listOf("50 | Stunde", "50 | Stunde")

        assertEquals(
            List(2) { "tally sum of 2: 100" },
            listOf(tallied(text, paid), tallied("Stunde: 50\nStunde: 50", hours)).map { it.first() }
        )
    }

    @Test
    fun `a tally of as many lines as a call may list says there may be more`() = runTest {
        val days = (1..ToolRegistry.MOST_ITEMS).map { "Tag $it" }
        val text = days.joinToString("\n") { "$it: 7 €" }

        assertEquals(
            listOf(true, false),
            listOf(days, days.drop(1)).map { named ->
                "If more count" in tallied(text, named.map { "7 € | $it" }).last()
            }
        )
    }
}
