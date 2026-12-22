package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val WIDTH_DP = 340
private const val PREVIEW_TEXT = "Details"

/**
 * A popover card by the element it opens from, below it or above when there is no room, kept inside the window; it
 * takes the keyboard while open.
 */
@Composable
fun NotekeaPopover(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    NotekeaPopupCard(onDismiss, Modifier.width(WIDTH_DP.dp)) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingL),
            content = content
        )
    }
}

@Preview
@Composable
private fun NotekeaPopoverPreview() {
    NotekeaPreviewThemes {
        NotekeaPopover({}) { Text(PREVIEW_TEXT) }
    }
}
