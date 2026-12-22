package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PREVIEW_CHAT = "Chat"
private const val PREVIEW_OUTLINE = "Outline"
private const val PREVIEW_RELATED = "Related"

/** Row of [NotekeaTab]s with the primary indicator under the selected one (right panel tabs). */
@Composable
fun NotekeaTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit
) {
    PrimaryTabRow(
        selectedTabIndex,
        modifier,
        MaterialTheme.colorScheme.surface,
        MaterialTheme.colorScheme.primary,
        tabs = tabs
    )
}

@Preview
@Composable
private fun NotekeaTabRowPreview() {
    NotekeaPreviewThemes {
        NotekeaTabRow(1) {
            NotekeaTab(PREVIEW_RELATED, false, {})
            NotekeaTab(PREVIEW_OUTLINE, true, {})
            NotekeaTab(PREVIEW_CHAT, false, {})
        }
    }
}
