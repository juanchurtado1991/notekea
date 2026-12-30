package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val HEIGHT_DP = 2

/**
 * A moving hairline in place of a divider while work of unknown length runs; [label] is announced to screen readers.
 */
@Composable
fun NotekeaLoadingLine(label: String, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier
            .fillMaxWidth()
            .height(height = HEIGHT_DP.dp)
            .semantics { contentDescription = label },
        MaterialTheme.colorScheme.primary,
        Color.Transparent,
        StrokeCap.Butt,
        0.dp
    )
}
