package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_TEXT = "Details"

/**
 * The card [NotekeaPopover] and the date field's calendar are in: below the element it opens from, or above when there
 * is no room, kept inside the window. It takes the keyboard while open; a click outside or Esc closes it.
 */
@Composable
internal fun NotekeaPopupCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val gap = with(LocalDensity.current) { NotekeaDimensions.SpacingXs.roundToPx() }

    Popup(
        remember(gap) { DropdownPositionProvider(gap) },
        onDismiss,
        PopupProperties(true)
    ) {
        Surface(
            modifier,
            MaterialTheme.shapes.medium,
            MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                NotekeaDimensions.BorderWidth,
                MaterialTheme.colorScheme.outline
            ),
            shadowElevation = NotekeaDimensions.SpacingS,
            content = content
        )
    }
}

@Preview
@Composable
private fun NotekeaPopupCardPreview() {
    NotekeaPreviewThemes {
        NotekeaPopupCard({}) { Text(PREVIEW_TEXT) }
    }
}
