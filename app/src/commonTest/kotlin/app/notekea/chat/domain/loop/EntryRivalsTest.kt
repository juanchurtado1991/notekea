package app.notekea.chat.domain.loop

import kotlin.test.Test
import kotlin.test.assertEquals

class EntryRivalsTest {
    // The 12B's blind pool, seed 13, 2026-11-29: "e-bike is 34 a day now" left every bike open, as e-bike was read
    // as bike.
    @Test
    fun `a word joined by hyphens tells its entry from those that write a part of it`() {
        val prices = listOf("| E-bike | € 32 |", "| City bike | € 14 |", "| Cargo bike | € 45 |")

        assertEquals(
            expected = listOf(prices[0]),
            actual = EntryRivals.of(
                task = "rental price list: e-bike is 34 a day now",
                note = "Price list",
                marked = prices[0],
                entries = prices
            )
        )
    }
}
