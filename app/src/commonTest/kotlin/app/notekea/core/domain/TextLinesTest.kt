package app.notekea.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TextLinesTest {
    private val text = "# Plan\n- [ ] Buy flour\n\nDone"

    @Test
    fun `a place is on the line people count from 1, the last one past the end`() {
        assertEquals(
            listOf(1, 1, 2, 2, 3, 4, 4),
            listOf(-3, 6, 7, 22, 23, 24, 99).map { text.lineNumberAt(it) }
        )
    }

    @Test
    fun `a line's place leaves its line break out, and is empty past the last line`() {
        assertEquals(
            listOf(0 until 6, 7 until 22, 23 until 23, 24 until 28, 29 until 29),
            (1..5).map { text.lineRangeOf(it) }
        )
    }

    @Test
    fun `a line starts after the line break before it and ends at its own`() {
        assertEquals(
            listOf(7 to 22, 23 to 23, 0 to 6, 24 to 28),
            listOf(10, 23, 0, 24).map {
                text.lineStartAt(index = it) to text.lineEndAt(it)
            }
        )
    }
}
