package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_BACKLINKS = "Backlinks"
private const val PREVIEW_RELATED = "Related"

/** One of a few exclusive views; its label is ellipsized when there is no room. */
@Composable
fun NotekeaTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Tab(
        selected,
        onClick,
        modifier.focusBorder(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.shapes.small
        ),
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text,
            Modifier.padding(vertical = NotekeaDimensions.SpacingS),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview
@Composable
private fun NotekeaTabPreview() {
    NotekeaPreviewThemes {
        NotekeaTabRow(0) {
            NotekeaTab(PREVIEW_RELATED, true, {})
            NotekeaTab(PREVIEW_BACKLINKS, false, {})
        }
    }
}
