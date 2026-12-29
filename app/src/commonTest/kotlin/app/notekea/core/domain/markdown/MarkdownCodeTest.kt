package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** Which lines of a text are code: fenced ones, and those indented as CommonMark reads them. */
class MarkdownCodeTest {
    @Test
    fun `an indented line is code unless it goes on a paragraph`() {
        val texts = listOf(
            "So:\n\n    a\n\n    b",
            "# Run it\n    a",
            "```\na\n```\n    b",
            "   ```\na\n      ```\nb",
            "Above\n\n---\n    a",
            "\ta",
            "    - a\n    b",
            "So:\n    a",
            "   a"
        )

        assertEquals(
            listOf(
                setOf(2, 4),
                setOf(1),
                setOf(0, 1, 2, 3),
                setOf(0, 1, 2),
                setOf(3),
                setOf(0),
                setOf(0, 1),
                emptySet(),
                emptySet()
            ),
            texts.map(MarkdownCode::linesOf)
        )
    }

    @Test
    fun `code in a list item is indented past the item's text`() {
        val texts = listOf(
            "- Run it\n\n      a",
            "1. Run it\n\n       a",
            "- Run it\n\n    more words",
            "- One\n\n    - Two\n\n        - Three",
            "- One\n\nWords\n\n    a"
        )

        assertEquals(
            listOf(setOf(2), setOf(2), emptySet(), emptySet(), setOf(4)),
            texts.map(MarkdownCode::linesOf)
        )
    }
}
