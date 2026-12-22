package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A long note's cards are made part by part: its sections in order, as many as fit, a long one cut at paragraphs. */
class NotePartsTest {
    private val sections = NoteSections(OutlineFinder())

    private fun partsOf(text: String, max: Int): List<String> = NoteParts.of(
        text,
        sections.of(text),
        max
    )

    @Test
    fun `a note that fits is one part, as it is`() {
        val text = "# Short\n\nOne line."

        assertEquals(
            listOf(text),
            partsOf(text, 100)
        )
    }

    @Test
    fun `sections are packed in order while they fit, and a long one is cut at its paragraphs`() {
        val first = "## One\n\n" + "a".repeat(30)
        val second = "## Two\n\n" + "b".repeat(30)
        val long = "## Three\n\n" + "c".repeat(50) + "\n\n" + "d".repeat(50)

        val parts = partsOf(
            listOf(first, second, long).joinToString("\n\n"),
            80
        )

        assertEquals(
            listOf("## One", "## Three", "ddddd"),
            parts.map {
                it.take(
                    it.indexOfFirst { char -> char == '\n' }.takeIf { i -> i > 0 } ?: 5
                )
            }
        )

        assertTrue(
            parts.all { it.length <= 80 }
        )

        assertTrue("## Two" in parts.first())
    }

    // The review of 2026-12-11: a code block with a blank line in it was cut in two, a long table in a row's middle.
    @Test
    fun `a code block is never cut, and a long table is cut between its rows`() {
        val code = "```\nval a = 1\n\nval b = 2\n```"
        val rows = (1..8).joinToString("\n") { "| row $it | value |" }
        val text = "## Code\n\n" + "x".repeat(30) + "\n\n" + code + "\n\n## Table\n\n" + rows

        val parts = partsOf(text, 60)

        assertTrue(
            parts.any {
                code in it
            },
            parts.toString()
        )

        assertTrue(
            parts
                .flatMap { it.lines() }
                .filter { it.startsWith("| row") }
                .size == 8,
            parts.toString()
        )
    }
}
