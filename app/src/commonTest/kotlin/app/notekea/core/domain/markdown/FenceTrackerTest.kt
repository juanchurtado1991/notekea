package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

class FenceTrackerTest {
    @Test
    fun `only a bare fence of the same character, at least as long, closes a code block`() {
        assertEquals(
            listOf(true, true, true, true, true, true, false),
            codeLines("````", "```", "~~~~~", "```` not a close", "x", "`````  ", "after")
        )
    }

    @Test
    fun `a line with text after the fence stays inside, and tildes do not close backticks`() {
        assertEquals(
            listOf(true, true, true, true, false),
            codeLines("```bash", "```bash", "~~~", "```", "after")
        )
    }

    @Test
    fun `a closing fence indented four spaces is code, as in CommonMark, and a line break after it does not count`() {
        assertEquals(
            listOf(true, true, true, false),
            codeLines("```", "    ```", "```\r", "after")
        )
    }

    // Bug hunt K5: a fence in a quote or under a list item was not code, so its sample tasks counted.
    @Test
    fun `a fence inside a quote or indented under a list item opens and closes a block`() {
        assertEquals(
            listOf(false, true, true, true, false, false, true, true, true, false),
            codeLines(
                "> Example",
                "> ```",
                "> - [ ] sample",
                ">```",
                "> after",
                "- Step",
                "    ```",
                "    - [ ] sample",
                "    ```",
                "- Next"
            )
        )
    }

    @Test
    fun `text outside a block is not code`() {
        assertEquals(
            listOf(false, false),
            codeLines("plain", "`` inline ``")
        )
    }

    @Test
    fun `a line is read in place from a longer text`() {
        val text = "```\ncode\n```\nafter"
        val tracker = FenceTracker()

        assertEquals(
            listOf(true, true, true, false),
            listOf(0..3, 4..8, 9..12, 13..18).map {
                tracker.read(text, it.first, it.last)
            }
        )
    }

    private fun codeLines(vararg lines: String): List<Boolean> {
        val tracker = FenceTracker()
        return lines.map { tracker.read(it) }
    }

    // A block left open in a quote took the rest of the note with it: its headings and its tasks were code.
    @Test
    fun `a block opened inside a quote ends with the quote, or with the quote inside it`() {
        assertEquals(
            listOf(true, true, false, false, true, true, false, true, true, true),
            codeLines(
                "> ```kotlin",
                "> val a = 1",
                "",
                "- [ ] task",
                "> > ```",
                "> > code",
                "> after",
                "> ```",
                "> code",
                "```"
            )
        )
    }
}
