package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The toolbar's line styles read a line as the editor's list keys do: quotes and tabs included. */
class LineStyleTest {
    @Test
    fun `a list item inside a quote is read as one, and a style keeps the quote`() {
        assertEquals(
            expected = listOf(true, true, "> - a", "> a", "> 1. a"),
            actual = listOf(
                LineStyle.Bullet.matches(line = "> - a"),
                LineStyle.Checklist.matches(line = "> - [ ] a"),
                LineStyle.Bullet.add(line = "> a", number = 1),
                LineStyle.Bullet.remove(line = "> - a"),
                LineStyle.Numbered.add(line = "> - a", number = 1)
            )
        )
    }

    @Test
    fun `a heading written with a tab or several spaces is one, and its marks go whole`() {
        assertEquals(
            expected = listOf(true, "## Title", "Title"),
            actual = listOf(
                LineStyle.Heading(level = 2).matches(line = "##\tTitle"),
                LineStyle.Heading(level = 2).add(line = "#   Title", number = 1),
                LineStyle.Heading(level = 1).remove(line = "#   Title")
            )
        )
    }
}
