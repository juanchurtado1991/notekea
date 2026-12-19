package app.notekea.editor.presentation.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.piece_note
import app.notekea.resources.piece_note_pick
import org.jetbrains.compose.resources.stringResource

/** The note a link leads to ([address]), chosen in the quick switcher and never typed: a wrong name breaks the link. */
@Composable
internal fun NotePickField(address: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val name = LinkResolver.withoutMarkdownExtension(target = percentDecoded(target = address))

    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        Text(
            text = stringResource(resource = Res.string.piece_note),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = NotekeaDimensions.CompactControlSize)
                .clip(shape = shape)
                .clickable(
                    onClickLabel = stringResource(resource = Res.string.piece_note_pick),
                    role = Role.Button,
                    onClick = onClick
                )
                .pointerHoverIcon(icon = PointerIcon.Hand),
            shape = shape,
            color = colors.surface,
            border = BorderStroke(width = NotekeaDimensions.BorderWidth, color = colors.outline)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = NotekeaDimensions.SpacingM,
                    vertical = NotekeaDimensions.SpacingS
                ),
                horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    modifier = Modifier.weight(weight = 1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Icon(
                    imageVector = NotekeaIcons.Find,
                    contentDescription = null,
                    modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                    tint = colors.onSurfaceVariant
                )

                Text(
                    text = stringResource(resource = Res.string.piece_note_pick),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Preview
@Composable
private fun NotePickFieldPreview() {
    NotekeaPreviewThemes { NotePickField(address = "Recipes/Arepas", onClick = {}) }
}
