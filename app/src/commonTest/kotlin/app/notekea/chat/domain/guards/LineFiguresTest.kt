package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.app.TallyTool
import app.notekea.chat.domain.turn.foundRead
import app.notekea.chat.domain.turn.foundWorked
import kotlin.test.Test
import kotlin.test.assertEquals

/** What is left of a budget's row (300 and 120 leave 180) is worked out of that one line, never of two. */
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
            listOf(true, false, false, false),
            texts.map {
                180.0 in LineFigures.workedOut(foundRead("Budget", it))
            }
        )
    }

    @Test
    fun `the figures of a line are read as the note writes its own`() {
        val note = foundRead("Teig", "Mehl 1.250 + 2.250 kg\nSalz 0.5 kg")

        assertEquals(true, 3.5 in LineFigures.workedOut(note))
    }

    // The pool, seed 11 (2026-12-15): four lessons' 840 passed for right beside the app's own "210 * 5 = 1050".
    @Test
    fun `a sum the app did is no line of a note`() {
        val results = listOf(
            foundWorked("calculate: 210 * 5 = 1050"),
            foundWorked("tally sum of 5: 1050\nCounted:\n- 210: 1050", TallyTool.NAME)
        )

        assertEquals(
            emptyList(),
            results.flatMap { LineFigures.workedOut(it) }
        )
    }
}
