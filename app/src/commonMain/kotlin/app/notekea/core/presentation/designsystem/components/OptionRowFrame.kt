package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/**
 * A whole-row button among a few options: full width, [fill] behind, a [border] line, the focus ring, padded; hovering
 * shows in [interaction].
 */
@Composable
internal fun Modifier.optionRowFrame(
    fill: Color,
    border: Color,
    interaction: MutableInteractionSource,
    isEnabled: Boolean,
    onClick: () -> Unit
): Modifier {
    val shape = MaterialTheme.shapes.small

    return fillMaxWidth()
        .clip(shape = shape)
        .background(color = fill)
        .border(
            width = NotekeaDimensions.BorderWidth,
            color = border,
            shape = shape
        ).focusBorder(color = MaterialTheme.colorScheme.primary, shape = shape)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = isEnabled,
            role = Role.Button,
            onClick = onClick
        ).pointerHoverIcon(icon = if (isEnabled) PointerIcon.Hand else PointerIcon.Default)
        .padding(
            NotekeaDimensions.SpacingM,
            NotekeaDimensions.SpacingS
        )
}
