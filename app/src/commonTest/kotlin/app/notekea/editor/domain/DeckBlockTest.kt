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
            listOf(
                DeckBlock.PlacedCard(
                    CardLine("Q one", "A one"),
                    first.indices
                ),
                DeckBlock.PlacedCard(
                    CardLine("Q two", "A two"),
                    text.rangeOf(second),
                    text.rangeOf("$second\n$schedule")
                )
            ),
            DeckBlock.of(text)?.cards
        )
    }

    @Test
    fun `a block with a line that is no card, or with no card at all, is no deck block`() {
        assertNull(DeckBlock.of("Q::A\nA plain line.\n"))
        assertNull(DeckBlock.of("Half a card::\n"))
    }

    private fun String.rangeOf(part: String): IntRange {
        val start = indexOf(part)
        return start until start + part.length
    }
}
