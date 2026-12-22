package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_CANCEL = "Cancel"
private const val PREVIEW_DELETE = "Delete note"
private const val PREVIEW_DISABLED = "Disabled"
private const val PREVIEW_OPEN = "Open folder…"
private const val PREVIEW_REMOVE = "Remove"
private const val PREVIEW_SHORTCUT = "Ctrl+O"
private const val DISABLED_ALPHA = 0.38f
private const val SHORTCUT_HINT_ALPHA = 0.72f
private val BUTTON_PADDING = PaddingValues(NotekeaDimensions.SpacingM, 0.dp)

/**
 * A text button in the four Notekea weights, as macOS's push button (5A): 24 dp tall, the secondary one white with a
 * fine border. [shortcutHint] shows the shortcut ("Ctrl+O", "⌘O") muted after the text, so it is discovered without
 * being the only way in. A focused button shows its focus as a border.
 */
@Composable
fun NotekeaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: NotekeaButtonStyle = NotekeaButtonStyle.PRIMARY,
    enabled: Boolean = true,
    shortcutHint: String? = null
) {
    val label: @Composable RowScope.() -> Unit = {
        Text(text, style = MaterialTheme.typography.labelLarge)
        shortcutHint?.let { ShortcutHint(it) }
    }

    // Read from the focus modifier, not from interactions: a dialog may focus the button before it collects them.
    var isFocused by remember { mutableStateOf(false) }

    // Material's 48 dp touch target is for phones: a pointer needs none around the 24 dp button.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        StyledButton(
            style,
            onClick,
            modifier
                .heightIn(min = NotekeaDimensions.PushButtonHeight)
                .onFocusChanged { isFocused = it.isFocused },
            enabled,
            borderOf(style, enabled, isFocused),
            label
        )
    }
}

@Composable
private fun StyledButton(
    style: NotekeaButtonStyle,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    border: BorderStroke?,
    label: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(NotekeaDimensions.PushButtonRadius)

    // The hand while it can be pressed, the arrow once disabled.
    val pointed = modifier.pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)

    when (style) {
        NotekeaButtonStyle.DESTRUCTIVE, NotekeaButtonStyle.PRIMARY -> {
            Button(
                onClick,
                pointed,
                enabled,
                shape,
                filledColors(style),
                border = border,
                contentPadding = BUTTON_PADDING
            ) { label() }
        }

        NotekeaButtonStyle.SECONDARY -> {
            OutlinedButton(
                onClick,
                pointed,
                enabled,
                shape,
                ButtonDefaults.outlinedButtonColors(
                    MaterialTheme.colorScheme.surface,
                    MaterialTheme.colorScheme.onSurface
                ),
                border = border,
                contentPadding = BUTTON_PADDING
            ) { label() }
        }

        NotekeaButtonStyle.TEXT -> {
            TextButton(
                onClick,
                pointed,
                enabled,
                shape,
                border = border,
                contentPadding = BUTTON_PADDING
            ) { label() }
        }
    }
}

/** The error colors for a destructive button, the primary ones otherwise. */
@Composable
private fun filledColors(style: NotekeaButtonStyle): ButtonColors = if (style == NotekeaButtonStyle.DESTRUCTIVE) {
    ButtonDefaults.buttonColors(
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.onError
    )
} else {
    ButtonDefaults.buttonColors()
}

/**
 * Keyboard focus is drawn as the button's own border (2 dp, on its shape, no gap): primary, or the text color on
 * filled buttons, where primary would not show. Unfocused, only the outlined button keeps its 1 dp outline.
 */
@Composable
private fun borderOf(
    style: NotekeaButtonStyle,
    enabled: Boolean,
    isFocused: Boolean
): BorderStroke? {
    val isFilled = style == NotekeaButtonStyle.PRIMARY || style == NotekeaButtonStyle.DESTRUCTIVE

    val focusColor = if (isFilled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary

    return when {
        isFocused -> {
            BorderStroke(NotekeaDimensions.FocusRingWidth, focusColor)
        }

        style == NotekeaButtonStyle.SECONDARY -> {
            val outline = MaterialTheme.colorScheme.outline
            val color = if (enabled) outline else outline.copy(DISABLED_ALPHA)
            BorderStroke(NotekeaDimensions.BorderWidth, color)
        }

        else -> {
            null
        }
    }
}

@Composable
private fun ShortcutHint(text: String) {
    Spacer(Modifier.width(NotekeaDimensions.SpacingS))

    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalContentColor.current.copy(SHORTCUT_HINT_ALPHA)
    )
}

@Preview
@Composable
private fun NotekeaButtonPreview() {
    NotekeaPreviewThemes {
        Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
            NotekeaButton(PREVIEW_OPEN, {}, shortcutHint = PREVIEW_SHORTCUT)

            NotekeaButton(PREVIEW_CANCEL, {}, style = NotekeaButtonStyle.SECONDARY)

            NotekeaButton(
                PREVIEW_DELETE,
                {},
                style = NotekeaButtonStyle.DESTRUCTIVE
            )

            NotekeaButton(PREVIEW_REMOVE, {}, style = NotekeaButtonStyle.TEXT)

            NotekeaButton(PREVIEW_DISABLED, {}, enabled = false)
        }
    }
}
