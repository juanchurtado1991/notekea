package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** Place it after size and before clip and click. */
fun Modifier.focusBorder(
    color: Color,
    shape: Shape,
    width: Dp = NotekeaDimensions.FocusRingWidth
): Modifier = this then FocusBorderElement(color, shape, width)
