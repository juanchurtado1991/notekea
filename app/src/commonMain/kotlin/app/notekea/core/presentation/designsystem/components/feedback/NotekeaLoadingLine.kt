package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val HEIGHT_DP = 2
private const val PREVIEW_LABEL = "Working"
private const val PREVIEW_WIDTH_DP = 240

/**
 * A hairline that moves while something unmeasured works (a request read by the model), in place of a divider: no
 * track, only the accent passing. [label] is what a screen reader announces.
 */
@Composable
fun NotekeaLoadingLine(label: String, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier
            .fillMaxWidth()
            .height(height = HEIGHT_DP.dp)
            .semantics { contentDescription = label },
        color = MaterialTheme.colorScheme.primary,
        trackColor = Color.Transparent,
        strokeCap = StrokeCap.Butt,
        gapSize = 0.dp
    )
}

@Preview
@Composable
private fun NotekeaLoadingLinePreview() {
    NotekeaPreviewThemes {
        NotekeaLoadingLine(
            label = PREVIEW_LABEL,
            modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)
        )
    }
}
