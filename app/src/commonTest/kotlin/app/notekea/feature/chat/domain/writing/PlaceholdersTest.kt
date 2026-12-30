package app.notekea.feature.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceholdersTest {
    @Test
    fun `words in brackets in code of any run of backticks are no slot`() {
        assertEquals(
            listOf(null, null, "[Sowing Month]"),
            listOf("Plant in `` `[Sowing Month]` ``", "Plant in `[Sowing Month]`", "Plant in [Sowing Month]")
                .map { Placeholders.slotIn(it, emptyList()) }
        )
    }

    @Test
    fun `a row's cells keep an escaped pipe and a link's, so a placeholder cell is one`() {
        val rows = listOf(
            "| (Pros \\| cons) | 2 |",
            "| [[Plan|Draft]] | (Insert the pros here) |",
            "| [[Plan|Draft]] | 2 |",
            "| [[Plan|(Draft)]] | 2 |"
        )

        assertEquals(listOf(true, true, false, false), rows.map { Placeholders.isIn(it, emptyList()) })
    }

    @Test
    fun `a row behind a quote's, a callout's or an item's marks is cut into its cells`() {
        val texts = listOf(
            "> | (Insert the pros here) | 2 |",
            "> [!note] Pros\n> | (Insert the pros here) | 2 |",
            "- | (Your name) | 2 |"
        )

        assertEquals(listOf(true, true, true), texts.map { Placeholders.isIn(it, emptyList()) })
    }
}
