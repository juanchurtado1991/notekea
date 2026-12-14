package app.notekea.editor.presentation.attachments

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.attachment_tab_hint
import org.jetbrains.compose.resources.stringResource

private const val PICTURE_DP = 280

/** A chart embedded in a note, drawn whole ([picture]) over its name; a click opens it in its editor ([onOpen]). */
@Composable
internal fun ChartEmbed(
    path: RelativePath,
    picture: @Composable (RelativePath, Modifier) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium

    val card = modifier
        .fillMaxWidth()
        .clip(shape = shape)
        .border(width = NotekeaDimensions.BorderWidth, color = colors.outlineVariant, shape = shape)
        .clickable(role = Role.Button, onClick = onOpen)
        // A hand, as over every other thing a click opens; the picture's own cursor never shows through.
        .pointerHoverIcon(icon = PointerIcon.Hand, overrideDescendants = true)

    Column(modifier = card) {
        picture(path, Modifier.fillMaxWidth().height(height = PICTURE_DP.dp))

        Text(
            text = path.name,
            modifier = Modifier.padding(horizontal = NotekeaDimensions.SpacingM),
            style = MaterialTheme.typography.labelLarge
        )

        Text(
            text = stringResource(resource = Res.string.attachment_tab_hint),
            modifier = Modifier.padding(
                start = NotekeaDimensions.SpacingM,
                end = NotekeaDimensions.SpacingM,
                bottom = NotekeaDimensions.SpacingS
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun ChartEmbedPreview() {
    NotekeaPreviewThemes {
        ChartEmbed(
            path = RelativePath(value = "Shop/Orders.canvas"),
            picture = { _, modifier ->
                val color = MaterialTheme.colorScheme.surfaceContainer
                Box(modifier = modifier.background(color = color))
            },
            onOpen = {}
        )
    }
}
