package app.notekea.core.presentation.designsystem.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.NotekeaWordmark
import app.notekea.core.presentation.designsystem.theme.LocalNotekeaCodeTextStyle
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme

/*
 * Developer-only gallery of the design system, rendered in the light and dark themes side by side.
 * Opened with `./gradlew :app:run -Pgallery`; never reachable from a packaged build, so its sample texts are
 * constants instead of string resources (ARCHITECTURE.md §7).
 */

@Composable
fun DesignSystemGallery() {
    Row(Modifier.fillMaxSize()) {
        GalleryColumn(
            LIGHT_TITLE,
            false,
            Modifier.weight(1f)
        )

        GalleryColumn(
            DARK_TITLE,
            true,
            Modifier.weight(1f)
        )
    }
}

@Composable
private fun GalleryColumn(title: String, darkTheme: Boolean, modifier: Modifier) {
    NotekeaTheme(darkTheme) {
        Surface(
            modifier.fillMaxHeight(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                Modifier
                    .verticalScroll(state = rememberScrollState())
                    .padding(NotekeaDimensions.SpacingXl),
                Arrangement.spacedBy(NotekeaDimensions.SpacingL)
            ) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                NotekeaWordmark()
                ButtonsSection()
                InputsSection()
                TreeSection()
                MarkdownSection()
                ContextMenuSection()
                ConfirmDialogSection()
                SplitPaneSection()
                TabsSection()
                DocumentTabsSection()
                PaletteSection()
                FeedbackSection()
                AttachmentsSection()
                ChatSection()
                StudySection()
                Text(CODE_SAMPLE, style = LocalNotekeaCodeTextStyle.current)
            }
        }
    }
}
