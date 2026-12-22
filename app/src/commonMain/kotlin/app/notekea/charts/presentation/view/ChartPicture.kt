package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartGeometry
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PADDING_DP = 12

/** A chart drawn whole in the room it is given, read only: a list's thumbnail, or a chart shown in a note. */
@Composable
fun ChartPicture(chart: Chart, description: String, modifier: Modifier = Modifier) {
    val paint = ChartPaint.current()
    val measurer = rememberTextMeasurer()
    val padding = with(LocalDensity.current) { PADDING_DP.dp.toPx() }

    Canvas(modifier.semantics { contentDescription = description }) {
        val view = ChartView.fitting(
            ChartGeometry.boundsOf(chart),
            size,
            padding,
            most = density
        )

        drawChart(chart, view, paint, measurer)
    }
}

@Preview
@Composable
private fun ChartPicturePreview() {
    NotekeaPreviewThemes {
        ChartPicture(
            ChartSamples.ORDERS,
            "Orders",
            Modifier.size(320.dp, 200.dp)
        )
    }
}
