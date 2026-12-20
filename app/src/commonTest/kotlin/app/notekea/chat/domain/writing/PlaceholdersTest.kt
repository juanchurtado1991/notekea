package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** The words in brackets a text leaves to fill, never inside code; a table's cells read as the editor cuts them. */
class PlaceholdersTest {
    // The sixth review of 2026-12-20: code of two backticks that holds one is code whole, as core reads it.
    @Test
    fun `words in brackets in code of any run of backticks are no slot`() {
        assertEquals(
            expected = listOf(null, null, "[Sowing Month]"),
            actual = listOf("Plant in `` `[Sowing Month]` ``", "Plant in `[Sowing Month]`", "Plant in [Sowing Month]")
                .map { Placeholders.slotIn(text = it, sources = emptyList()) }
        )
    }

    // The ninth review of 2026-12-20: a row was cut at every pipe, an escaped one and a wiki link's too, so
    // "(Pros \| cons)" was two halves, neither a placeholder.
    @Test
    fun `a row's cells keep an escaped pipe and a link's, so a placeholder cell is one`() {
        val rows = listOf(
            "| (Pros \\| cons) | 2 |",
            "| [[Plan|Draft]] | (Insert the pros here) |",
            "| [[Plan|Draft]] | 2 |",
            "| [[Plan|(Draft)]] | 2 |"
        )

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = rows.map { Placeholders.isIn(text = it, sources = emptyList()) }
        )
    }
}
