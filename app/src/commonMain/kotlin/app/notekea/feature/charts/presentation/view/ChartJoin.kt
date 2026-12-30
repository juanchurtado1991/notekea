package app.notekea.feature.charts.presentation.view

import androidx.compose.ui.geometry.Offset

internal data class ChartJoin(
    val start: Offset,
    val end: Offset,
    val target: String?
)
