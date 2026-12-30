package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.turn.foundRead
import kotlin.test.Test
import kotlin.test.assertEquals

class TableSumsTest {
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

    @Test
    fun `a column is summed with its signs, by the marks its note writes`() {
        val read = foundRead("Kasse", "| Was | Preis |\n|---|---|\n| Miete | 1.250 € |\n| Rabatt | -0,50 € |")
        val alone = foundRead("Kasse", "| Was | Preis |\n|---|---|\n| Miete | 1.250 € |\n| Rabatt | -50 € |")

        assertEquals(
            listOf(
                "sums of the columns of the table read: Preis 1249.5",
                "sums of the columns of the table read: Preis 1200"
            ),
            listOf(read, alone).map { TableSums.of("| Summe | 0 |", "Kasse.md", listOf(it)) }
        )
    }
}
