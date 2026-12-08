package app.notekea.editor.domain

import app.notekea.core.notes.domain.CardLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeckBlockTest {
    @Test
    fun `a block of cards gives each card and where its line starts, schedules and comments left out`() {
        val text =
            "Q one::A one <!--source: A one.-->\n\n- Q two::A two\n<!--SR:!2026-12-01,3,250-->\n\n"

        assertEquals(
            expected = listOf(
                DeckBlock.PlacedCard(
                    card = CardLine(question = "Q one", answer = "A one"),
                    start = 0
                ),
                DeckBlock.PlacedCard(
                    card = CardLine(question = "Q two", answer = "A two"),
                    start = text.indexOf(string = "- Q two")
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
}
