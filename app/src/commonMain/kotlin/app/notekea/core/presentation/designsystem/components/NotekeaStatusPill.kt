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
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val FILL_ALPHA = 0.16f
private const val DOT_DP = 6
private const val PILL_VERTICAL_DP = 2

@Composable
fun NotekeaStatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(
                color = color.copy(FILL_ALPHA),
                shape = CircleShape
            ).padding(NotekeaDimensions.SpacingS, PILL_VERTICAL_DP.dp),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(size = DOT_DP.dp)
                .background(color, CircleShape)
        )

        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
