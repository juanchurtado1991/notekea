package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** One reading of what opens a line, for every reader outside the editor. */
class LineMarksTest {
    private fun read(line: String): List<Any?> = LineMarks.of(line = line).run {
        listOf(indent, quoteDepth, isCallout, headingLevel, marker, taskState, isTableRow, text)
    }

    @Test
    fun `a line's marks are told apart from its words`() {
        assertEquals(
            expected = listOf(
                listOf("", 0, false, 2, "", null, false, "Rent ##"),
                listOf("  ", 0, false, 0, "-", ' ', false, "Buy milk"),
                listOf("", 2, false, 0, "12.", '/', false, "Half done"),
                listOf("", 1, true, 0, "", null, false, "Title"),
                listOf("\t", 0, false, 0, "", null, true, "a | b |"),
                listOf("", 0, false, 0, "*", null, false, ""),
                listOf("", 0, false, 0, "", null, false, "#tag and *emphasis*"),
                listOf("", 0, false, 0, "", null, false, "1234567890. ten digits")
            ),
            actual = listOf(
                "## Rent ##",
                "  - [ ] Buy milk",
                ">> 12. [/] Half done",
                "> [!note]- Title",
                "\t| a | b |",
                "*",
                "#tag and *emphasis*",
                "1234567890. ten digits"
            ).map(::read)
        )
    }

    @Test
    fun `a heading's title loses its closing marks, a box and a block start where they are written`() {
        val heading = LineMarks.of(line = "### C# ###")
        val task = LineMarks.of(line = "> - [x] Done")

        assertEquals(
            expected = listOf("C#", true, true, 2, 4, 8),
            actual = listOf(
                heading.headingTitle,
                task.isDone,
                task.isCheckbox,
                task.blockStart,
                task.boxStart,
                task.textStart
            )
        )
    }
}
