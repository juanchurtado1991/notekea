package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalNotekeaCodeTextStyle
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val PREVIEW_LOCATE = "Locate…"
private const val PREVIEW_PATH = "attachments/plate.png"
private const val PREVIEW_TITLE = "This file is missing"

/**
 * Placeholder for an embedded file that cannot be found, with a button to choose it, which then takes the embed's
 * place; none without [onLocate].
 */
@Composable
fun NotekeaMissingFile(
    title: String,
    path: String,
    locateLabel: String,
    onLocate: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth(),
        MaterialTheme.shapes.small,
        colors.surfaceVariant,
        border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outline)
    ) {
        Row(
            Modifier.padding(NotekeaDimensions.SpacingM),
            Arrangement.spacedBy(NotekeaDimensions.SpacingM),
            Alignment.CenterVertically
        ) {
            Icon(
                NotekeaIcons.MissingFile,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                colors.onSurfaceVariant
            )

            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )

                Text(
                    path,
                    style = LocalNotekeaCodeTextStyle.current.copy(colors.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onLocate != null) {
                NotekeaButton(
                    locateLabel,
                    onLocate,
                    // The note's menu for the file is at the card's corner, beside the button.
                    Modifier.padding(end = NotekeaDimensions.CompactControlSize),
                    NotekeaButtonStyle.SECONDARY
                )
            }
        }
    }
}

@Preview
@Composable
private fun NotekeaMissingFilePreview() {
    NotekeaPreviewThemes {
        NotekeaMissingFile(
            PREVIEW_TITLE,
            PREVIEW_PATH,
            PREVIEW_LOCATE,
            {}
        )
    }
}
