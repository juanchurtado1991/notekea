package app.notekea.connections.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

/**
 * A section's [title] at the note's foot, starting where its rows and the note's text do, with its [count] at the end
 * and room above that sets it apart; one that folds ([onToggle]) has a chevron after the title.
 */
@Composable
internal fun ConnectionsHeader(
    title: String,
    count: Int?,
    isOpen: Boolean = true,
    onToggle: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small

    val click = onToggle?.let {
        Modifier
            .clickable(role = Role.Button, onClick = it)
            .pointerHoverIcon(PointerIcon.Hand)
    } ?: Modifier

    Row(
        Modifier
            .padding(top = NotekeaDimensions.SpacingXl)
            .fillMaxWidth()
            .focusBorder(color = colors.primary, shape = shape)
            .clip(shape = shape)
            .then(other = click)
            .padding(
                NotekeaDimensions.SpacingM,
                NotekeaDimensions.SpacingXs
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onSurfaceVariant
        )

        if (onToggle != null) {
            Icon(
                if (isOpen) NotekeaIcons.Collapse else NotekeaIcons.Expand,
                null,
                Modifier.size(NotekeaDimensions.BadgeIconSize),
                colors.onSurfaceVariant
            )
        }

        Spacer(Modifier.weight(1f))

        count?.let {
            Text(
                it.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun ConnectionsHeaderPreview() {
    NotekeaPreviewThemes {
        Column {
            ConnectionsHeader("Linked from", 1)
            ConnectionsHeader("Already linked", 2, false, {})
        }
    }
}
