package app.notekea.connections.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** A line of Connections that says why a tab lists nothing, or what went wrong, in the muted color. */
@Composable
fun ConnectionsMuted(text: String) {
    NotekeaMutedText(
        text,
        Modifier.padding(
            NotekeaDimensions.SpacingM,
            NotekeaDimensions.SpacingS
        )
    )
}

@Preview
@Composable
private fun ConnectionsMutedPreview() {
    NotekeaPreviewThemes { ConnectionsMuted("No note links here yet.") }
}
