package app.notekea.core.presentation.designsystem.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions.CompactControlSize
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions.IconSize
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions.SpacingXl

private const val PREVIEW_TITLE = "General"
private const val TITLE_ROW_DP = 32

/**
 * Where a button on the title's row of a [NotekeaSettingsPage] goes, from the page's top end corner: centered on the
 * title, its icon lined up with the groups' right edge.
 */
val NotekeaSettingsPageCorner = PaddingValues(
    top = SpacingXl + (TITLE_ROW_DP.dp - CompactControlSize) / 2,
    end = SpacingXl - (CompactControlSize - IconSize) / 2
)

/**
 * One section of Settings: its [title] on the left in the notes' serif, then its groups, scrolling when they do not
 * fit. The dialog's close button sits on the title's row, at [NotekeaSettingsPageCorner].
 */
@Composable
fun NotekeaSettingsPage(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()

    NotekeaScrollArea(state = scrollState, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(state = scrollState)
                .padding(all = NotekeaDimensions.SpacingXl),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingL)
        ) {
            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = CompactControlSize)
                    .height(height = TITLE_ROW_DP.dp)
                    .wrapContentHeight(align = Alignment.CenterVertically),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            content()
        }
    }
}

@Preview
@Composable
private fun NotekeaSettingsPagePreview() {
    NotekeaPreviewThemes { NotekeaSettingsPage(title = PREVIEW_TITLE) {} }
}
