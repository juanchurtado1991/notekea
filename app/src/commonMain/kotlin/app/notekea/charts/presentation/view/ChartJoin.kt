package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.Offset

/** An arrow being drawn, on screen: from [start] to [end], the side of the box [target] it snaps to or the pointer. */
internal data class ChartJoin(
    val start: Offset,
    val end: Offset,
    val target: String?
)
