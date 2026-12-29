package app.notekea.chat.domain.tools.app

import kotlin.test.Test
import kotlin.test.assertEquals

/** The amount of a line is the figure with a currency, whichever it is, before any other figure. */
class LineAmountTest {
    // Only $, € and £ were currencies: of "₹450" beside two people, the two were added up.
    @Test
    fun `a figure with any currency's sign is the line's amount`() {
        val lines = listOf("| Dinner | ₹450 | 2 |", "ramen ¥1,200 for 3", "taxi 80 ₺, 4 seats", "gas $38, 12 l")

        assertEquals(
            listOf<Double?>(450.0, 1200.0, 80.0, 38.0),
            lines.map { LineAmount.of(it)?.value }
        )
    }

    // The review of 2026-12-28: "3 x EUR45" was 3, as a letter comes right before the 45.
    @Test
    fun `the digit of a unit is no amount, and a figure after a currency's letters is`() {
        assertEquals(
            listOf<Double?>(12.0, 6.0, 45.0, 120.0, 120.0, 45.0, 5.0),
            listOf(
                "Küche: 12 m2",
                "Bad 6m2",
                "3 x EUR45",
                "2 nights EUR120",
                "Night 2 EUR120",
                "2x45",
                "2026-08-05 EUR5"
            ).map { LineAmount.of(it)?.value }
        )
    }
}
