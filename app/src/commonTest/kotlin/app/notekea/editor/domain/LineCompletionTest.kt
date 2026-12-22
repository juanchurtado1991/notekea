package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Typing how an element starts and pressing Enter gives the element. Asked for by the developer on 2026-12-18. */
class LineCompletionTest {
    @Test
    fun `a fence, a table's header and a video's address start an element`() {
        assertEquals(
            listOf(
                LineCompletion.CODE,
                LineCompletion.CODE,
                LineCompletion.TABLE,
                LineCompletion.VIDEO
            ),
            listOf("```kotlin", "~~~", "| Name | Price |", VIDEO).map { atEnd(it) }
        )
    }

    @Test
    fun `text, an empty row, a fence that ends its code and a row of a table are only broken`() {
        val texts = listOf(
            "Text",
            "",
            "| | |",
            "See $VIDEO",
            "```\ncode\n```",
            "```\n| a | b |",
            "| a | b |\n| --- | --- |\n| c | d |"
        )

        assertEquals(
            texts.map { null },
            texts.map { atEnd(it) }
        )
    }

    @Test
    fun `a line is completed only from its end`() {
        assertNull(LineCompletion.of("```kotlin", 3))
    }

    @Test
    fun `a header gets its divider and an empty row, an escaped pipe in its cell`() {
        assertEquals(
            "| a\\|b | c |\n| --- | --- |\n|  |  |",
            LineCompletion.tableOf("| a\\|b | c |")
        )
    }

    private fun atEnd(text: String): LineCompletion? = LineCompletion.of(
        text,
        text.length
    )

    private companion object {
        const val VIDEO = "https://youtu.be/abcdefghijk"
    }
}
