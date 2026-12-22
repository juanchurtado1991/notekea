package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.Size
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartNodeKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the chart editor holds while it shows: what a second click writes in, and how the chart first fits. */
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

    // The charts review: a file's box was written in, and its words turned it into the path's text.
    @Test
    fun `a second click writes in a text box, not in a file's`() {
        assertEquals(
            listOf("t", null),
            listOf(secondClickOn("t"), secondClickOn("f"))
        )
    }

    // The charts review: a wide chart fitted below the least zoom, which the wheel could not get back to.
    @Test
    fun `a chart too wide to fit is shown at the least scale`() {
        val wide = chart.copy(chart.nodes + chart.nodes.first().copy("w", x = 20_000))
        val editing = ChartEditing({ wide })

        editing.fit(
            Size(800f, 600f),
            1f
        )

        assertEquals(0.25f, editing.view?.scale)
    }

    // A render at density 1.6: the boxes drew at their pixel size, too small for their words.
    @Test
    fun `a chart that fits is shown at its own size in dp, whatever the screen's density`() {
        val editing = ChartEditing({ chart })

        editing.fit(
            Size(3000f, 2000f),
            2f
        )

        assertEquals(2f, editing.view?.scale)
    }

    private companion object {
        const val DOUBLE_TAP = 350L
    }
}
