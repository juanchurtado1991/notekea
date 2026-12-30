package app.notekea.feature.charts.presentation.view

import androidx.compose.ui.geometry.Size
import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartNode
import app.notekea.feature.charts.domain.ChartNodeKind
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartEditingTest {
    private val chart = Chart(
        listOf(
            ChartNode("t", "Step", 0, 0, 200, 70),
            ChartNode(
                "f",
                "Notes/Plan.md",
                300,
                0,
                200,
                70,
                kind = ChartNodeKind.FILE
            )
        ),
        emptyList()
    )

    private fun secondClickOn(id: String): String? {
        val editing = ChartEditing({ chart })
        editing.click(0L, DOUBLE_TAP, false, id)
        editing.click(100L, DOUBLE_TAP, false, id)
        return editing.writing
    }

    @Test
    fun `a second click writes in a text box, not in a file's`() {
        assertEquals(listOf("t", null), listOf(secondClickOn("t"), secondClickOn("f")))
    }

    @Test
    fun `a chart too wide to fit is shown at the least scale`() {
        val wide = chart.copy(chart.nodes + chart.nodes.first().copy("w", x = 20_000))
        val editing = ChartEditing({ wide })

        editing.fit(Size(800f, 600f), 1f)

        assertEquals(0.25f, editing.view?.scale)
    }

    @Test
    fun `a chart that fits is shown at its own size in dp, whatever the screen's density`() {
        val editing = ChartEditing({ chart })

        editing.fit(Size(3000f, 2000f), 2f)

        assertEquals(2f, editing.view?.scale)
    }

    private companion object {
        const val DOUBLE_TAP = 350L
    }
}
