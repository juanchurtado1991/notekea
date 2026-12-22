package app.notekea.core.presentation.designsystem.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme

/**
 * Renders a `@Preview` in the light theme above the dark one (stacked, as Android Studio limits preview width), setting
 * the theme explicitly because `@PreviewLightDark` does not reach desktop previews.
 */
@Composable
fun NotekeaPreviewThemes(content: @Composable () -> Unit) {
    Column {
        listOf(false, true).forEach { darkTheme ->
            NotekeaTheme(darkTheme) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.padding(NotekeaDimensions.SpacingL)) { content() }
                }
            }
        }
    }
}
