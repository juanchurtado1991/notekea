package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartGeometry

/**
 * What is written in: a box over its frame ([isBox]), or an arrow's label at its middle, and the change its words make.
 */
internal class WordsTarget(
    val text: String,
    val frame: Rect,
    val isBox: Boolean,
    val edit: (String) -> ChartEdit
) {
    companion object {
        private const val LABEL_WIDTH = 160f
        private const val LABEL_HEIGHT = 34f

        /** The box or arrow [id] of [chart] as [view] shows it; null when there is none. */
        fun of(chart: Chart, id: String, view: ChartView): WordsTarget? {
            val node = chart.nodeOf(id = id)

            if (node != null) {
                val topLeft = view.screenOf(
                    x = node.x.toFloat(),
                    y = node.y.toFloat()
                )

                val frame = Rect(
                    offset = topLeft,
                    size = Size(
                        width = node.width * view.scale,
                        height = node.height * view.scale
                    )
                )

                return WordsTarget(text = node.text, frame = frame, isBox = true) {
                    ChartEdit.Write(id = id, text = it)
                }
            }

            val edge = chart.edges.firstOrNull { it.id == id } ?: return null
            val ends = ChartGeometry.endsOf(chart = chart, edge = edge) ?: return null

            val middle = view.screenOf(
                x = (ends.start.x + ends.end.x) / 2,
                y = (ends.start.y + ends.end.y) / 2
            )

            val frame = Rect(
                left = middle.x - LABEL_WIDTH / 2,
                top = middle.y - LABEL_HEIGHT / 2,
                right = middle.x + LABEL_WIDTH / 2,
                bottom = middle.y + LABEL_HEIGHT / 2
            )

            return WordsTarget(text = edge.label, frame = frame, isBox = false) {
                ChartEdit.Label(id = id, text = it)
            }
        }
    }
}
