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

    @Test
    fun `a paragraph's line is a title's text, a marked or blank one is not, and tags only when asked`() {
        val lines = listOf("Rent", "  Rent", "#recipe", "- item", "> quote", "# Rent", "| a |", " ")

        assertEquals(
            expected = listOf(true, true, true, false, false, false, false, false),
            actual = lines.map { MarkdownBlocks.isSetextText(line = it) }
        )

        assertEquals(
            expected = listOf(true, true, false, false, false, false, false, false),
            actual = lines.map { MarkdownBlocks.isSetextText(line = it, isTagLineText = false) }
        )
    }
}
