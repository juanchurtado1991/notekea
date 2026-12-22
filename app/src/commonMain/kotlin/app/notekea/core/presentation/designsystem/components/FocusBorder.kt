package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/**
 * Keyboard focus drawn as a [width] stroke just inside [shape], over the content, without changing the layout, while
 * the focus target after it is focused. Place it after size and before clip and click.
 */
fun Modifier.focusBorder(
    color: Color,
    shape: Shape,
    width: Dp = NotekeaDimensions.FocusRingWidth
): Modifier = this then FocusBorderElement(color, shape, width)
