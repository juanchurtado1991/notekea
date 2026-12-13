package app.notekea.chat.domain.tool.change

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 6 (batch 17b, 2026-12-12): "agregale un paso al final: servir con frijoles negros" drew the arepas again
 * with "Cooked? -> Yes: Serve… -> No: Continue cooking", a decision no note writes, the one the tool's example showed.
 */
class ChartStepsWrittenTest {
    @Test
    fun `a chart's steps and decisions are only those the notes or the task write`() {
        val described = ChangeTools.makeChart.description

        assertEquals(
            expected = listOf(true, true),
            actual = listOf(
                "each step one the notes or the task write, never one of yours" in described,
                "A decision, only where they write one" in described
            )
        )
    }
}
