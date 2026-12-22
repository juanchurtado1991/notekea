package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val ACCENT_WIDTH_DP = 3
private const val PREVIEW_HINT = "Open note"
private const val PREVIEW_TEXT = "Soak the corn flour for ten minutes, then shape the dough into discs."
private const val PREVIEW_TITLE = "Arepas › Dough"

/**
 * A note shown inside another (`![[Other note]]`, as Obsidian embeds it): a bar in the accent color down its left
 * side, its [title] with what a click on it does ([openHint], [onOpen] opens the note), then its [content], the
 * rendered text of the note or of one of its sections.
 */
@Composable
fun NotekeaEmbeddedNote(
    title: String,
    openHint: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth(),
        MaterialTheme.shapes.small,
        colors.surface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outline)
    ) {
        // The bar is drawn, not laid out: a row sized to its content's intrinsic height cannot hold a picture or
        // another embed, which have no intrinsic size.
        val bar = colors.primary

        Box(
            Modifier.drawBehind {
                drawRect(
                    bar,
                    size = Size(
                        ACCENT_WIDTH_DP.dp.toPx(),
                        size.height
                    )
                )
            }
        ) {
            Column(
                Modifier.padding(NotekeaDimensions.SpacingM),
                Arrangement.spacedBy(NotekeaDimensions.SpacingS)
            ) {
                Title(title, openHint, onOpen)
                content()
            }
        }
    }
}

@Composable
private fun Title(title: String, openHint: String, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        Modifier
            .focusBorder(color = colors.primary, shape = MaterialTheme.shapes.small)
            .clip(shape = MaterialTheme.shapes.small)
            .clickable(onClickLabel = openHint, role = Role.Button, onClick = onOpen)
            .pointerHoverIcon(PointerIcon.Hand, true),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Icon(
            NotekeaIcons.Note,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            colors.primary
        )

        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            openHint,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Preview
@Composable
private fun NotekeaEmbeddedNotePreview() {
    NotekeaPreviewThemes {
        NotekeaEmbeddedNote(PREVIEW_TITLE, PREVIEW_HINT, {}) {
            Text(PREVIEW_TEXT, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
