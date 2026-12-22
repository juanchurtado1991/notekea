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
            val node = chart.nodeOf(id)

            if (node != null) {
                val topLeft = view.screenOf(
                    node.x.toFloat(),
                    node.y.toFloat()
                )

                val frame = Rect(
                    topLeft,
                    Size(
                        node.width * view.scale,
                        node.height * view.scale
                    )
                )

                return WordsTarget(node.text, frame, true) {
                    ChartEdit.Write(id, it)
                }
            }

            val edge = chart.edges.firstOrNull { it.id == id } ?: return null
            val ends = ChartGeometry.endsOf(chart, edge) ?: return null

            val middle = view.screenOf(
                (ends.start.x + ends.end.x) / 2,
                (ends.start.y + ends.end.y) / 2
            )

            val frame = Rect(
                middle.x - LABEL_WIDTH / 2,
                middle.y - LABEL_HEIGHT / 2,
                middle.x + LABEL_WIDTH / 2,
                middle.y + LABEL_HEIGHT / 2
            )

            return WordsTarget(edge.label, frame, false) {
                ChartEdit.Label(id, it)
            }
        }
    }
}
