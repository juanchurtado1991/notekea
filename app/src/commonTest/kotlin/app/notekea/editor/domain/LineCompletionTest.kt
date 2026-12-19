package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Typing how an element starts and pressing Enter gives the element. Asked for by the developer on 2026-12-18. */
class LineCompletionTest {
    @Test
    fun `a fence, a table's header and a video's address start an element`() {
        assertEquals(
            expected = listOf(
                LineCompletion.CODE,
                LineCompletion.CODE,
                LineCompletion.TABLE,
                LineCompletion.VIDEO
            ),
            actual = listOf("```kotlin", "~~~", "| Name | Price |", VIDEO).map { atEnd(text = it) }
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
            expected = texts.map { null },
            actual = texts.map { atEnd(text = it) }
        )
    }

    @Test
    fun `a line is completed only from its end`() {
        assertNull(actual = LineCompletion.of(text = "```kotlin", cursor = 3))
    }

    @Test
    fun `a header gets its divider and an empty row, an escaped pipe in its cell`() {
        assertEquals(
            expected = "| a\\|b | c |\n| --- | --- |\n|  |  |",
            actual = LineCompletion.tableOf(header = "| a\\|b | c |")
        )
    }

    private fun atEnd(text: String): LineCompletion? = LineCompletion.of(
        text = text,
        cursor = text.length
    )

    private companion object {
        const val VIDEO = "https://youtu.be/abcdefghijk"
    }
}
