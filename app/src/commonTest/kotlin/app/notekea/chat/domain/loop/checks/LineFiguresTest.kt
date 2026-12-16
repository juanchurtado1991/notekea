package app.notekea.chat.domain.loop.checks

import kotlin.test.Test
import kotlin.test.assertEquals

/** Practice 21 (2026-12-15): 180 left of a budget's row was held back, though the row says 300 and 120. */
class LineFiguresTest {
    @Test
    fun `what is left of a row is worked out of its line, never of two lines or of a line of many figures`() {
        val texts = listOf(
            "| Garden | 300 | 120 |",
            "Planned 300\nSpent 120",
            "1 2 3 4 300 120",
            // The review of 2026-12-15: a day is no figure to add up (192 less 12).
            "2026-12-09 | 192"
        )

        assertEquals(
            expected = listOf(true, false, false, false),
            actual = texts.map {
                180.0 in LineFigures.workedOut(text = it)
            }
        )
    }
}
