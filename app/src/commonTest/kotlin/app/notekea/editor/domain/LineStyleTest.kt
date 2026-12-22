package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The toolbar's line styles read a line as the editor's list keys do: quotes and tabs included. */
class LineStyleTest {
    @Test
    fun `a list item inside a quote is read as one, and a style keeps the quote`() {
        assertEquals(
            listOf(true, true, "> - a", "> a", "> 1. a"),
            listOf(
                LineStyle.Bullet.matches("> - a"),
                LineStyle.Checklist.matches("> - [ ] a"),
                LineStyle.Bullet.add("> a", 1),
                LineStyle.Bullet.remove("> - a"),
                LineStyle.Numbered.add("> - a", 1)
            )
        )
    }

    @Test
    fun `a heading written with a tab or several spaces is one, and its marks go whole`() {
        assertEquals(
            listOf(true, "## Title", "Title"),
            listOf(
                LineStyle.Heading(level = 2).matches("##\tTitle"),
                LineStyle.Heading(level = 2).add("#   Title", 1),
                LineStyle.Heading(level = 1).remove("#   Title")
            )
        )
    }
}
