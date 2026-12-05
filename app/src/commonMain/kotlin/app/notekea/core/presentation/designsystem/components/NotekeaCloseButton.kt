package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val PREVIEW_LABEL = "Close"

/**
 * The X that closes a dialog (Settings, About), in the muted gray of every other icon button; it sits on the title's
 * row so it is found there. Esc closes too, so it takes no focus.
 */
@Composable
fun NotekeaCloseButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    NotekeaIconButton(
        icon = NotekeaIcons.Close,
        label = label,
        onClick = onClick,
        modifier = modifier,
        takesFocus = false
    )
}

@Preview
@Composable
private fun NotekeaCloseButtonPreview() {
    NotekeaPreviewThemes { NotekeaCloseButton(label = PREVIEW_LABEL, onClick = {}) }
}
