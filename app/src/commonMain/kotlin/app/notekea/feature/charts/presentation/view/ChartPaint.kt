package app.notekea.feature.charts.presentation.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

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
        @Composable
        fun current(): ChartPaint {
            val colors = MaterialTheme.colorScheme

            return ChartPaint(
                colors.onSurfaceVariant,
                colors.surface,
                colors.primary,
                colors.onSurface,
                colors.tertiary,
                colors.surfaceVariant,
                colors.secondaryContainer,
                MaterialTheme.typography.bodyMedium
            )
        }
    }
}
