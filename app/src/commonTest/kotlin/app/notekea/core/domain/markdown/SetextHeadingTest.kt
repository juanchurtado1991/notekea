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

    // The seventh review of 2026-12-20: a paragraph in a list item or a quote goes on past its first line; dashes
    // under it end the item and are a rule, as CommonMark reads them.
    @Test
    fun `a line goes on in a list item or a quote lazily or indented, and a paragraph after a blank leaves it`() {
        val lines = listOf("- One", "  two", "", "  three", "Four", "> q", "lazy", "", "Five")
        var was = false

        val read = lines.mapIndexed { index, line ->
            MarkdownBlocks.isInItemOrQuote(
                line = line,
                isParagraphGoingOn = lines.getOrNull(index = index - 1)?.isNotBlank() == true,
                wasInItemOrQuote = was
            ).also { was = it }
        }

        assertEquals(
            expected = listOf(true, true, true, true, true, true, true, true, false),
            actual = read
        )
    }
}
