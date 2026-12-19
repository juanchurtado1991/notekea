package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_DETAIL = "Words 412 · Links 3"
private const val PREVIEW_LINE = "Edited today · 412 words"

/**
 * [content] with a card on hover, below it: [card] in the surface color with an outline and a shadow, for detail too
 * rich for a plain tooltip's line (a note's info as a small table).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotekeaCardTooltip(card: @Composable () -> Unit, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Below
        ),
        tooltip = {
            // In another layer of the window, like NotekeaTooltip's: selection there crashed across layers.
            DisableSelection {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = NotekeaDimensions.BorderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = NotekeaDimensions.SpacingS
                ) {
                    Box(modifier = Modifier.padding(vertical = NotekeaDimensions.SpacingXs)) {
                        card()
                    }
                }
            }
        },
        state = rememberTooltipState(),
        hasAction = false,
        content = content
    )
}

@Preview
@Composable
private fun NotekeaCardTooltipPreview() {
    NotekeaPreviewThemes {
        NotekeaCardTooltip(card = { Text(text = PREVIEW_DETAIL) }) { Text(text = PREVIEW_LINE) }
    }
}
