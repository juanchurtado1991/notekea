package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** One rule for a table's cells: unescaped pipes outside wiki links, between a first and a last pipe. */
class TableRowTest {
    @Test
    fun `a row is cut at its pipes, not at an escaped one nor one in a link`() {
        val lines =
            listOf("| a | b |", "| a \\| b | c |  ", "| [[Note|label]] | 2 |", "| a | b", "a | b |", "|")

        assertEquals(
            expected = listOf(
                listOf("a", "b"),
                listOf("a \\| b", "c"),
                null,
                null,
                null,
                null
            ),
            actual = lines.map { TableRow.cellsOf(line = it) }
        )
    }

    @Test
    fun `an indented row is a row, and the row under a header lines its columns up`() {
        assertEquals(
            expected = listOf(listOf("a", "b"), true, true, false),
            actual = listOf(
                TableRow.cellsOf(line = "  | a | b |"),
                TableRow.isDelimiterRow(line = "|---|:-:|"),
                TableRow.isDelimiterRow(line = " | --: | :-- |"),
                TableRow.isDelimiterRow(line = "| --- | x |")
            )
        )
    }

    @Test
    fun `a row with no closing pipe is one only when it is not needed, as GFM writes it`() {
        assertEquals(
            expected = listOf(null, listOf("Rent", "870", "12"), false, true),
            actual = listOf(
                TableRow.cellsOf(line = "| Rent | 870 | 12"),
                TableRow.cellsOf(line = "| Rent | 870 | 12", isClosingPipeNeeded = false),
                TableRow.isDelimiterRow(line = "| --- | ---"),
                TableRow.isDelimiterRow(line = "| --- | ---", isClosingPipeNeeded = false)
            )
        )
    }

    @Test
    fun `a row opens with a pipe, is cut without its last one, and reads as its cells joined`() {
        assertEquals(
            expected = listOf(true, false, true, false, "Rent | 870", "Rent, 870", listOf(0, 9)),
            actual = listOf(
                TableRow.opensRow(text = "| a |"),
                TableRow.opensRow(text = " | a |"),
                TableRow.isCut(line = "| a | b"),
                TableRow.isCut(line = " | a | "),
                TableRow.withoutEdges(line = "| Rent | 870 |"),
                TableRow.cellsJoined(line = "| Rent | 870 |", separator = ", "),
                TableRow.pipesOf(row = "| a \\| b |")
            )
        )
    }

    @Test
    fun `a delimiter row says each column's alignment, outer pipes or not`() {
        assertEquals(
            expected = listOf(
                listOf(TableAlignment.NONE, TableAlignment.CENTER),
                listOf(TableAlignment.LEFT, TableAlignment.RIGHT)
            ),
            actual = listOf("| --- | :-: |", ":-- | --:").map {
                TableAlignment.ofRow(delimiterRow = it)
            }
        )
    }
}
