package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** The words in brackets a text leaves to fill, never inside code; a table's cells read as the editor cuts them. */
class PlaceholdersTest {
    // The sixth review of 2026-12-20: code of two backticks that holds one is code whole, as core reads it.
    @Test
    fun `words in brackets in code of any run of backticks are no slot`() {
        assertEquals(
            listOf(null, null, "[Sowing Month]"),
            listOf("Plant in `` `[Sowing Month]` ``", "Plant in `[Sowing Month]`", "Plant in [Sowing Month]")
                .map { Placeholders.slotIn(it, emptyList()) }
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
            listOf(true, true, false, false),
            rows.map { Placeholders.isIn(it, emptyList()) }
        )
    }

    // The tenth review of 2026-12-20: a row behind a quote's, a callout's or an item's marks was read as no row.
    @Test
    fun `a row behind a quote's, a callout's or an item's marks is cut into its cells`() {
        val texts = listOf(
            "> | (Insert the pros here) | 2 |",
            "> [!note] Pros\n> | (Insert the pros here) | 2 |",
            "- | (Your name) | 2 |"
        )

        assertEquals(
            listOf(true, true, true),
            texts.map { Placeholders.isIn(it, emptyList()) }
        )
    }
}
