package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_BACKLINKS = "Backlinks"
private const val PREVIEW_BADGE_COUNT = 12
private const val PREVIEW_RELATED = "Related"

/**
 * Tab for the right panel (Related, Backlinks, Outline, Chat) with an optional count badge. In a narrow panel the
 * label is ellipsized first; the badge number never wraps.
 */
@Composable
fun NotekeaTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int? = null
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
        Row(
            Modifier.padding(vertical = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text,
                Modifier.weight(1f, false),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            badgeCount?.let {
                Badge(
                    Modifier.padding(start = NotekeaDimensions.SpacingXs),
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.onTertiary
                ) {
                    Text(
                        it.toString(),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun NotekeaTabPreview() {
    NotekeaPreviewThemes {
        NotekeaTabRow(0) {
            NotekeaTab(PREVIEW_RELATED, true, {})

            NotekeaTab(
                PREVIEW_BACKLINKS,
                false,
                {},
                badgeCount = PREVIEW_BADGE_COUNT
            )
        }
    }
}
