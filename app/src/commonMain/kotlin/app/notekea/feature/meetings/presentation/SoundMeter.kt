package app.notekea.feature.meetings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val BARS = 24
private const val BAR_WIDTH_DP = 3
private const val BAR_HEIGHT_DP = 16

/** How loud it sounds now, [level] from 0 to 1. */
@Composable
internal fun SoundMeter(level: Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Row(modifier, Arrangement.spacedBy(BAR_WIDTH_DP.dp)) {
        repeat(BARS) { bar ->
            val color = if (bar < level * BARS) colors.primary else colors.surfaceVariant
            Box(Modifier.size(BAR_WIDTH_DP.dp, BAR_HEIGHT_DP.dp).background(color, CircleShape))
        }
    }
}
