package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val UNDERLINE_DP = 2
private const val FOCUS_RADIUS_DP = 5

/** The shape a choice's keyboard focus is drawn in. */
internal val segmentShape = RoundedCornerShape(size = FOCUS_RADIUS_DP.dp)

/** The hairline under every selector's row of choices, on which the chosen one's line sits. */
internal fun Modifier.segmentBaseline(colors: ColorScheme): Modifier = drawBehind {
    val line = NotekeaDimensions.BorderWidth.toPx()

    drawRect(
        color = colors.outlineVariant,
        topLeft = Offset(
            x = 0f,
            y = size.height - line
        ),
        size = Size(width = size.width, height = line)
    )
}

/** A choice of a selector: the chosen one underlined in the theme's accent, the others plain. */
internal fun Modifier.segmentUnderline(isSelected: Boolean, colors: ColorScheme): Modifier {
    if (!isSelected) return this

    return drawBehind {
        val line = UNDERLINE_DP.dp.toPx()

        drawRect(
            color = colors.tertiary,
            topLeft = Offset(
                x = 0f,
                y = size.height - line
            ),
            size = Size(width = size.width, height = line)
        )
    }
}
