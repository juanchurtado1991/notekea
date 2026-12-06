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
        nodes = listOf(
            ChartNode(id = "t", text = "Step", x = 0, y = 0, width = 200, height = 70),
            ChartNode(
                id = "f",
                text = "Notes/Plan.md",
                x = 300,
                y = 0,
                width = 200,
                height = 70,
                kind = ChartNodeKind.FILE
            )
        ),
        edges = emptyList()
    )

    private fun secondClickOn(id: String): String? {
        val editing = ChartEditing(chart = { chart })
        editing.click(at = 0L, doubleTap = DOUBLE_TAP, isAdding = false, id = id)
        editing.click(at = 100L, doubleTap = DOUBLE_TAP, isAdding = false, id = id)
        return editing.writing
    }

    // The charts review: a file's box was written in, and its words turned it into the path's text.
    @Test
    fun `a second click writes in a text box, not in a file's`() {
        assertEquals(
            expected = listOf("t", null),
            actual = listOf(secondClickOn(id = "t"), secondClickOn(id = "f"))
        )
    }

    // The charts review: a wide chart fitted below the least zoom, which the wheel could not get back to.
    @Test
    fun `a chart too wide to fit is shown at the least scale`() {
        val wide = chart.copy(nodes = chart.nodes + chart.nodes.first().copy(id = "w", x = 20_000))
        val editing = ChartEditing(chart = { wide })

        editing.fit(
            size = Size(width = 800f, height = 600f),
            density = 1f
        )

        assertEquals(expected = 0.25f, actual = editing.view?.scale)
    }

    // A render at density 1.6: the boxes drew at their pixel size, too small for their words.
    @Test
    fun `a chart that fits is shown at its own size in dp, whatever the screen's density`() {
        val editing = ChartEditing(chart = { chart })

        editing.fit(
            size = Size(width = 3000f, height = 2000f),
            density = 2f
        )

        assertEquals(expected = 2f, actual = editing.view?.scale)
    }

    private companion object {
        const val DOUBLE_TAP = 350L
    }
}
