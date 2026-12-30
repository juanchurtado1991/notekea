package app.notekea.connections.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

@Composable
fun ConnectionsMuted(text: String) {
    NotekeaMutedText(text, Modifier.padding(NotekeaDimensions.SpacingM, NotekeaDimensions.SpacingS))
}
