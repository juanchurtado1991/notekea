package app.notekea.feature.chat.domain.tools.change

import kotlin.test.Test
import kotlin.test.assertTrue

class ChartStepsWrittenTest {
    @Test
    fun `a chart draws a decision only where the notes or the task give one`() {
        val described = ChangeTools.makeChart.description
        val rule = "draw one only where the notes or the task give a choice or ask for one"
        assertTrue(rule in described)
    }
}
