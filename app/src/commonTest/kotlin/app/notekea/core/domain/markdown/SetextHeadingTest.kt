package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** One setext rule for every reader, CommonMark's: an underline of `=` or `-` under a paragraph's line. */
class SetextHeadingTest {
    @Test
    fun `an underline is one run of = or -, up to three spaces before it and blanks after`() {
        val lines =
            listOf("===", "---", "   -", "=  \t", "    ---", "- - -", "-=-", "***", "== =", "")

        assertEquals(
            expected = listOf(1, 2, 2, 1, 0, 0, 0, 0, 0, 0),
            actual = lines.map { MarkdownBlocks.setextLevelOf(line = it) }
        )
    }

    // The seventh review of 2026-12-20: a row's pipe was taken for a mark; with no delimiter row under it, GFM reads
    // `| a |` over `---` as a title, as intellij-markdown does.
    @Test
    fun `a paragraph's line is a title's text, a pipe's too, an item, quote, heading or blank one is not`() {
        val lines = listOf("Rent", "  Rent", "#recipe", "- item", "> quote", "# Rent", "| a |", " ")

        assertEquals(
            expected = listOf(true, true, true, false, false, false, true, false),
            actual = lines.map { MarkdownBlocks.isSetextText(line = it) }
        )

        assertEquals(
            expected = listOf(true, true, false, false, false, false, true, false),
            actual = lines.map { MarkdownBlocks.isSetextText(line = it, isTagLineText = false) }
        )
    }

    // The eighth review of 2026-12-20: a pipe's line was a title's words even as a table's row, so the dashes under a
    // table's last row made a title of it; GFM ends the table there and reads them as a rule.
    @Test
    fun `a row's line is a title's words only outside a table, one with a delimiter row above it`() {
        val tables = listOf(
            listOf("| a | b |"),
            listOf("| a | b |", "| - | - |"),
            listOf("| a | b |", "| - | - |", "| 1 | 2 |"),
            listOf("| - | - |", "| 1 | 2 |"),
            listOf("| a | b |", "| - | - |", "", "| 1 | 2 |"),
            listOf("| a | b |", "| - | - |", "Rent", "| 1 | 2 |")
        )

        assertEquals(
            expected = listOf(false, true, true, false, false, false),
            actual = tables.map { TableRow.isInTable(linesUp = it.asReversed().asSequence()) }
        )

        assertEquals(
            expected = listOf(true, false),
            actual = listOf(false, true).map {
                MarkdownBlocks.isSetextText(line = "| 1 | 2 |", isTableRow = it)
            }
        )
    }
}
