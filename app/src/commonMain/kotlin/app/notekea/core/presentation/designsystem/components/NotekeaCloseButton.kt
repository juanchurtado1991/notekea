package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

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
