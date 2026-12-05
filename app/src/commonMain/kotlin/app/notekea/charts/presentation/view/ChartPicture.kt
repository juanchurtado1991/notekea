package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartGeometry

private const val PADDING_DP = 12

/** A chart drawn whole in the room it is given, read only: a list's thumbnail, or a chart shown in a note. */
@Composable
internal fun ChartPicture(chart: Chart, modifier: Modifier = Modifier) {
    val paint = chartPaint()
    val measurer = rememberTextMeasurer()
    val padding = with(LocalDensity.current) { PADDING_DP.dp.toPx() }

    Canvas(modifier = modifier) {
        val view = ChartView.fitting(
            frame = ChartGeometry.boundsOf(chart = chart),
            size = size,
            padding = padding
        )

        drawChart(chart = chart, view = view, paint = paint, measurer = measurer)
    }
}
