package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val PREVIEW_LABEL = "Close"

/** Esc closes too, so it takes no focus. */
@Composable
fun NotekeaCloseButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    NotekeaIconButton(
        NotekeaIcons.Close,
        label,
        onClick,
        modifier,
        takesFocus = false
    )
}

@Preview
@Composable
private fun NotekeaCloseButtonPreview() {
    NotekeaPreviewThemes { NotekeaCloseButton(PREVIEW_LABEL, {}) }
}
