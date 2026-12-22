package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** One rule for a table's cells: unescaped pipes outside wiki links, between a first and a last pipe. */
class TableRowTest {
    @Test
    fun `a row is cut at its pipes, not at an escaped one nor one in a link`() {
        val lines = listOf("| a | b |", "| a \\| b | c |  ", "| [[Note|label]] | 2 |", "| a | b", "a | b |", "|")

        assertEquals(
            listOf(
                listOf("a", "b"),
                listOf("a \\| b", "c"),
                null,
                null,
                null,
                null
            ),
            lines.map { TableRow.cellsOf(it) }
        )
    }

    @Test
    fun `an indented row is a row, and the row under a header lines its columns up`() {
        assertEquals(
            listOf(listOf("a", "b"), true, true, false),
            listOf(
                TableRow.cellsOf("  | a | b |"),
                TableRow.isDelimiterRow("|---|:-:|"),
                TableRow.isDelimiterRow(" | --: | :-- |"),
                TableRow.isDelimiterRow("| --- | x |")
            )
        )
    }

    @Test
    fun `a row with no closing pipe is one only when it is not needed, as GFM writes it`() {
        assertEquals(
            listOf(null, listOf("Rent", "870", "12"), false, true),
            listOf(
                TableRow.cellsOf("| Rent | 870 | 12"),
                TableRow.cellsOf("| Rent | 870 | 12", false),
                TableRow.isDelimiterRow("| --- | ---"),
                TableRow.isDelimiterRow("| --- | ---", false)
            )
        )
    }

    @Test
    fun `a row opens with a pipe, is cut without its last one, and reads as its cells joined`() {
        assertEquals(
            listOf(true, false, true, false, "Rent | 870", "Rent, 870", listOf(0, 9)),
            listOf(
                TableRow.opensRow("| a |"),
                TableRow.opensRow(" | a |"),
                TableRow.isCut("| a | b"),
                TableRow.isCut(" | a | "),
                TableRow.withoutEdges("| Rent | 870 |"),
                TableRow.cellsJoined("| Rent | 870 |", ", "),
                TableRow.pipesOf("| a \\| b |")
            )
        )
    }

    @Test
    fun `a delimiter row says each column's alignment, outer pipes or not`() {
        assertEquals(
            listOf(
                listOf(TableAlignment.NONE, TableAlignment.CENTER),
                listOf(TableAlignment.LEFT, TableAlignment.RIGHT)
            ),
            listOf("| --- | :-: |", ":-- | --:").map {
                TableAlignment.ofRow(it)
            }
        )
    }
}
