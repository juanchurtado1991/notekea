package app.notekea.chat.domain.tools.change

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Suite3 6 (batch 17b, 2026-12-12): "agregale un paso al final: servir con frijoles negros" drew the arepas again
 * with "Cooked? -> Yes: Serve… -> No: Continue cooking", a decision no note writes, the one the tool's example showed.
 */
class ChartStepsWrittenTest {
    @Test
    fun `a chart draws a decision only where the notes or the task give one`() {
        val described = ChangeTools.makeChart.description
        val rule = "draw one only where the notes or the task give a choice or ask for one"
        assertTrue(actual = rule in described)
    }
}
