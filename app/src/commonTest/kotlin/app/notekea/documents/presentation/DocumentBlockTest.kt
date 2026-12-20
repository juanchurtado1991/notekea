package app.notekea.documents.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

/** A document's text as the viewer's blocks: headings by level, table rows without their rule, ranges kept. */
class DocumentBlockTest {
    @Test
    fun `headings, paragraphs and table rows keep the range of the text they cover`() {
        val text = "## Page 1\n\nTrams climb.\n\n| Item | Cost |\n| --- | --- |\n| Pass | 40 |\n"
        val blocks = DocumentBlock.of(text = text)

        assertEquals(
            expected = listOf(
                Triple("Page 1", 2, false),
                Triple("Trams climb.", 0, false),
                Triple("Item   Cost", 0, true),
                Triple("Pass   40", 0, true)
            ) to "Trams climb.",
            actual = blocks.map {
                Triple(it.text, it.level, it.isTableRow)
            } to text.substring(blocks[1].range)
        )
    }

    @Test
    fun `a heading written with a tab or several spaces is one, its text without them`() {
        assertEquals(
            expected = listOf("Page 2" to 1, "Notes" to 2),
            actual = DocumentBlock.of(text = "#\tPage 2\n##   Notes").map {
                it.text to it.level
            }
        )
    }

    @Test
    fun `a table row's cells are cut as the editor cuts them, also with no spaces around a pipe`() {
        assertEquals(
            expected = listOf("Pass   40", "a \\| b   c"),
            actual = DocumentBlock.of(text = "| Pass|40 |\n| a \\| b | c |").map { it.text }
        )
    }

    // Review of 2026-12-20: only a rule written "| ---" was left out; "|---|---|" and "| :-- | --: |" showed as rows.
    @Test
    fun `a table's rule is left out however its cells are written`() {
        val text = "| Item | Cost |\n|---|---|\n| Pass | 40 |\n| :-- | --: |\n| Bus | 2 |"

        assertEquals(
            expected = listOf("Item   Cost", "Pass   40", "Bus   2"),
            actual = DocumentBlock.of(text = text).map { it.text }
        )
    }

    // The third review of 2026-12-20: a rule with no closing pipe, left out before the grammar work, was shown.
    @Test
    fun `a table's rule with no closing pipe is left out too`() {
        val text = "| Item | Cost |\n| --- | ---\n| Pass | 40 |"

        assertEquals(
            expected = listOf("Item   Cost", "Pass   40"),
            actual = DocumentBlock.of(text = text).map { it.text }
        )
    }
}
