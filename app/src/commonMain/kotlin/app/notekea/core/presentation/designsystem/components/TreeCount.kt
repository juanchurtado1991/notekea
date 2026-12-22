package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_COUNT = "12"

/** A folder's item count at the end of its row, in the row's muted [color]. */
@Composable
internal fun TreeCount(text: String, color: Color) {
    Spacer(Modifier.width(NotekeaDimensions.SpacingS))
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}

@Preview
@Composable
private fun TreeCountPreview() {
    NotekeaPreviewThemes {
        TreeCount(PREVIEW_COUNT, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
