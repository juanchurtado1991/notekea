package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val BAR_HEIGHT_DP = 10

/**
 * Placeholder for a loading row, a tree row's height; static on purpose, so there is no shimmer to disable for reduced
 * motion.
 */
@Composable
fun NotekeaSkeletonRow(widthFraction: Float, modifier: Modifier = Modifier, depth: Int = 0) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height = NotekeaDimensions.TreeRowHeight)
            .padding(
                NotekeaDimensions.SpacingM + NotekeaDimensions.TreeIndent * depth,
                end = NotekeaDimensions.SpacingS
            ),
        Alignment.CenterStart
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction = widthFraction)
                .height(height = BAR_HEIGHT_DP.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.shapes.extraSmall
                )
        )
    }
}
