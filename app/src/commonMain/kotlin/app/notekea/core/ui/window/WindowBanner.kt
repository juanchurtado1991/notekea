package app.notekea.core.ui.window

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.designsystem.theme.NotekeaDimensions

private const val BANNER_MAX_WIDTH_DP = 640

/** A popup, to sit over a dialog, that takes no keyboard from what is being written. */
@Composable
internal fun WindowBanner(message: String, onDismiss: () -> Unit) = Popup(Alignment.TopCenter) {
    ErrorBanner(
        message,
        Modifier.padding(NotekeaDimensions.SpacingL).widthIn(max = BANNER_MAX_WIDTH_DP.dp),
        onDismiss
    )
}
