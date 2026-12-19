package app.notekea.editor.domain

import app.notekea.core.notes.domain.CardLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeckBlockTest {
    @Test
    fun `a block of cards gives each card and its lines, schedules and comments left out`() {
        val second = "- Q two::A two"
        val schedule = "<!--SR:!2026-12-01,3,250-->"
        val first = "Q one::A one <!--source: A one.-->"

        val text = "$first\n\n$second\n$schedule\n\n"

        assertEquals(
            expected = listOf(
                DeckBlock.PlacedCard(
                    card = CardLine(question = "Q one", answer = "A one"),
                    line = first.indices
                ),
                DeckBlock.PlacedCard(
                    card = CardLine(question = "Q two", answer = "A two"),
                    line = text.rangeOf(part = second),
                    whole = text.rangeOf(part = "$second\n$schedule")
                )
            ),
            actual = DeckBlock.of(text = text)?.cards
        )
    }

    @Test
    fun `a block with a line that is no card, or with no card at all, is no deck block`() {
        assertNull(actual = DeckBlock.of(text = "Q::A\nA plain line.\n"))
        assertNull(actual = DeckBlock.of(text = "Half a card::\n"))
    }

    private fun String.rangeOf(part: String): IntRange {
        val start = indexOf(string = part)
        return start until start + part.length
    }
}
