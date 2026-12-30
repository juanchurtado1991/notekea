package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/**
 * A row that is not [enabled] cannot be clicked and shows its title muted; [onClickLabel] tells screen readers what a
 * click does.
 */
@Composable
fun NotekeaListItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth().focusBorder(
            colors.primary,
            MaterialTheme.shapes.small
        ),
        MaterialTheme.shapes.small,
        colors.surface,
        colors.onSurface
    ) {
        Row(
            Modifier
                .clickable(
                    enabled = enabled,
                    onClickLabel = onClickLabel,
                    role = Role.Button,
                    onClick = onClick
                ).padding(
                    NotekeaDimensions.SpacingM,
                    NotekeaDimensions.SpacingS
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ListItemTexts(
                title,
                enabled,
                Modifier.weight(1f),
                supportingText
            )

            trailingContent?.let {
                Spacer(Modifier.width(NotekeaDimensions.SpacingM))
                it()
            }
        }
    }
}

@Composable
private fun ListItemTexts(
    title: String,
    enabled: Boolean,
    modifier: Modifier,
    supportingText: String?
) {
    val colors = MaterialTheme.colorScheme

    Column(modifier) {
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) LocalContentColor.current else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        supportingText?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
