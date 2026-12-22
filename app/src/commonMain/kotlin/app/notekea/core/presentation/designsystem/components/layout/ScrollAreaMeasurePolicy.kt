package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints

/**
 * [NotekeaScrollArea]'s layout: the content at its size, the scrollbar as tall as it on its right edge. The area's
 * intrinsic size is the content's, so a parent can ask how tall it would be without measuring the scrollbar against an
 * endless height.
 */
internal object ScrollAreaMeasurePolicy : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints
    ): MeasureResult {
        val content = measurables.first().measure(
            constraints.copy(0, minHeight = 0)
        )

        val width = maxOf(content.width, constraints.minWidth)
        val height = maxOf(content.height, constraints.minHeight)
        val bar = measurables.last().measure(Constraints.fixedHeight(height))

        return layout(width, height) {
            content.placeRelative(0, 0)

            bar.placeRelative(
                width - bar.width,
                0
            )
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int
    ): Int = measurables.first().minIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int
    ): Int = measurables.first().maxIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int
    ): Int = measurables.first().minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int
    ): Int = measurables.first().maxIntrinsicWidth(height)
}
