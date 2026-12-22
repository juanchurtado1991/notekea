package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val BAR_WIDTH_DP = 3
private const val PREVIEW_TEXT = "An embedded note's frame"

/**
 * The frame of an embedded note or of its notice: a bordered card with a [bar] down its start. The bar is drawn, not
 * laid out: a row sized to its content's intrinsic height cannot hold a picture or another embed, which have none.
 */
@Composable
internal fun NotekeaEmbedFrame(
    bar: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth(),
        MaterialTheme.shapes.small,
        colors.surface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outline)
    ) {
        Box(
            Modifier.drawBehind {
                drawRect(
                    bar,
                    size = Size(
                        BAR_WIDTH_DP.dp.toPx(),
                        size.height
                    )
                )
            }
        ) {
            Column(
                Modifier.padding(NotekeaDimensions.SpacingM),
                Arrangement.spacedBy(NotekeaDimensions.SpacingS),
                content = content
            )
        }
    }
}

@Preview
@Composable
private fun NotekeaEmbedFramePreview() {
    NotekeaPreviewThemes {
        NotekeaEmbedFrame(MaterialTheme.colorScheme.primary) { Text(PREVIEW_TEXT) }
    }
}
