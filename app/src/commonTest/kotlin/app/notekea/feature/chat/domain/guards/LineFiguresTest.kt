package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.tools.app.TallyTool
import app.notekea.feature.chat.domain.turn.foundRead
import app.notekea.feature.chat.domain.turn.foundWorked
import kotlin.test.Test
import kotlin.test.assertEquals

class LineFiguresTest {
    @Test
    fun `what is left of a row is worked out of its line, never of two lines or of a line of many figures`() {
        val texts = listOf(
            "| Garden | 300 | 120 |",
            "Planned 300\nSpent 120",
            "1 2 3 4 300 120",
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

    @Test
    fun `a sum the app did is no line of a note`() {
        val results = listOf(
            foundWorked("calculate: 210 * 5 = 1050"),
            foundWorked("tally sum of 5: 1050\nCounted:\n- 210: 1050", TallyTool.NAME)
        )

        assertEquals(emptyList(), results.flatMap { LineFigures.workedOut(it) })
    }
}
