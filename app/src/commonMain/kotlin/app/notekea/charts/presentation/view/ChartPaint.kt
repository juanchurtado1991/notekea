package app.notekea.charts.presentation.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/** The theme's colors and type a chart is drawn in: boxes on the surface, the accent for what is chosen. */
internal class ChartPaint(
    val line: Color,
    val box: Color,
    val border: Color,
    val text: Color,
    val chosen: Color,
    val group: Color,
    val sticky: Color,
    val textStyle: TextStyle
) {
    companion object {
        /** The colors and type of the theme in use. */
        @Composable
        fun current(): ChartPaint {
            val colors = MaterialTheme.colorScheme

            return ChartPaint(
                line = colors.onSurfaceVariant,
                box = colors.surface,
                border = colors.primary,
                text = colors.onSurface,
                chosen = colors.tertiary,
                group = colors.surfaceVariant,
                sticky = colors.secondaryContainer,
                textStyle = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
