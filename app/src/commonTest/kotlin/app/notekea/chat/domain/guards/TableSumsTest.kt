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

    // The final review of 2026-12-28: a column written with its currency was not summed, nor a minus told from none.
    @Test
    fun `a column is summed with its signs, by the marks its note writes`() {
        val read = foundRead("Kasse", "| Was | Preis |\n|---|---|\n| Miete | 1.250 € |\n| Rabatt | -0,50 € |")
        val alone = foundRead("Kasse", "| Was | Preis |\n|---|---|\n| Miete | 1.250 € |\n| Rabatt | -50 € |")

        assertEquals(
            listOf(
                "sums of the columns of the table read: Preis 1249.5",
                "sums of the columns of the table read (1.250 read as 1250, as nothing there tells thousands from " +
                    "decimals): Preis 1200"
            ),
            listOf(read, alone).map { TableSums.of("| Summe | 0 |", "Kasse.md", listOf(it)) }
        )
    }
}
