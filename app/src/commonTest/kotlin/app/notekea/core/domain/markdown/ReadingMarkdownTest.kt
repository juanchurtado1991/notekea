package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingMarkdownTest {
    private val reading = ReadingMarkdown()

    @Test
    fun `every callout header becomes a paragraph of its own, nested ones too, never in code`() {
        val markdown = "> [!note] Title\n> Body\n>\n> > [!tip]- Inner\n> > More\n```\n> [!bug] In code\n```"

        assertEquals(
            "> [!note] Title\n>\n> Body\n>\n> > [!tip]- Inner\n> >\n> > More\n```\n> [!bug] In code\n```",
            reading.prepare(markdown)
        )
    }

    @Test
    fun `code inside quotes loses only as many quote marks as it is deep`() {
        assertEquals(
            listOf("val servings = 6\nprintln(servings)", "> kept\ncode", "no quotes"),
            listOf(
                reading.unquoted("> val servings = 6\n> println(servings)", 1),
                reading.unquoted("> > > kept\n> > code", 2),
                reading.unquoted("no quotes", 0)
            )
        )
    }

    @Test
    fun `tasks checked with a capital X read as checked, other X stay`() {
        val markdown = "- [X] Done\n1. [X] Numbered\n> - [X] Quoted\n[X] not a task\n```\n- [X] code\n```"

        assertEquals(
            "- [x] Done\n1. [x] Numbered\n> - [x] Quoted\n[X] not a task\n```\n- [X] code\n```",
            reading.prepare(markdown)
        )
    }

    @Test
    fun `a shorter fence inside a longer one does not end the code`() {
        val markdown = "````\n```\n- [X] inside\n````\n- [X] outside"

        assertEquals(
            "````\n```\n- [X] inside\n````\n- [x] outside",
            reading.prepare(markdown)
        )
    }
}
