package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val HEIGHT_DP = 6

/**
 * A thin progress bar; [fraction] runs from 0 to 1, or is null for an indeterminate bar. [label] is announced to screen
 * readers.
 */
@Composable
fun NotekeaProgressBar(
    label: String,
    fraction: Float?,
    modifier: Modifier = Modifier,
    height: Dp = HEIGHT_DP.dp
) {
    val barModifier = modifier
        .height(height = height)
        .semantics { contentDescription = label }

    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant

    if (fraction == null) {
        LinearProgressIndicator(
            barModifier,
            color,
            track,
            StrokeCap.Round
        )
    } else {
        LinearProgressIndicator(
            { fraction.coerceIn(0f, 1f) },
            barModifier,
            color,
            track,
            StrokeCap.Round,
            0.dp,
            {}
        )
    }
}
