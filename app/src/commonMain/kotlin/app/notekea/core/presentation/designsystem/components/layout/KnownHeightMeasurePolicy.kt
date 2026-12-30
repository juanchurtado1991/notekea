package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.unit.Dp

internal class KnownHeightMeasurePolicy(private val height: Dp) : MeasurePolicy by ScrollAreaMeasurePolicy {
    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int
    ): Int = height.roundToPx()

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int
    ): Int = height.roundToPx()
}
