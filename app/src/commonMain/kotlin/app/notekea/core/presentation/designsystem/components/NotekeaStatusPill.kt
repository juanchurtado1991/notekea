package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val FILL_ALPHA = 0.16f
private const val DOT_DP = 6
private const val PILL_VERTICAL_DP = 2
private val PREVIEW_STATUSES = listOf("TODO", "IN PROGRESS", "DONE", "BLOCKED")

/** A status as a pill (design 2B, 2026-12-14): a dot and its name in [color], on a faint fill of it. */
@Composable
fun NotekeaStatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(
                color = color.copy(alpha = FILL_ALPHA),
                shape = CircleShape
            )
            .padding(horizontal = NotekeaDimensions.SpacingS, vertical = PILL_VERTICAL_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(size = DOT_DP.dp)
                .background(color = color, shape = CircleShape)
        )

        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview
@Composable
private fun NotekeaStatusPillPreview() {
    NotekeaPreviewThemes {
        Row(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
            PREVIEW_STATUSES.forEachIndexed { index, status ->
                NotekeaStatusPill(
                    text = status,
                    color = NotekeaColors.statusAt(index = index)
                )
            }
        }
    }
}
