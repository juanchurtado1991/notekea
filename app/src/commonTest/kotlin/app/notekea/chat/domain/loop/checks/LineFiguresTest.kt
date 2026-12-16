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
                180.0 in LineFigures.workedOut(found = "read \"Budget\" (9 words):\n$it")
            }
        )
    }

    // The pool, seed 11 (2026-12-15): four lessons' 840 passed for right beside the app's own "210 * 5 = 1050".
    @Test
    fun `a sum the app did is no line of a note`() {
        val results =
            listOf("calculate: 210 * 5 = 1050", "tally sum of 5: 1050\nCounted:\n- 210: 1050")

        assertEquals(
            expected = emptyList(),
            actual = results.flatMap { LineFigures.workedOut(found = it) }
        )
    }
}
