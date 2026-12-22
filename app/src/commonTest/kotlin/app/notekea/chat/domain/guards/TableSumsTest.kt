package app.notekea.chat.domain.guards

import app.notekea.chat.domain.turn.foundRead
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sums of the columns of a table read, for a row added under it. */
class TableSumsTest {
    // The code review of 2026-12-20 (X9): an escaped pipe in a cell cut it in two, and the table was not found.
    @Test
    fun `a cell with an escaped pipe is one cell`() {
        val read = foundRead("Budget", "| Item | Cost |\n|---|---|\n| Rent \\| flat | 870 |\n| Food | 300 |")

        assertEquals(
            "sums of the columns of the table read: Cost 1170",
            TableSums.of(
                "| Total | 1170 |",
                "Budget.md",
                listOf(read)
            )
        )
    }
}
