package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** A folder's item count at the end of its row, in the row's muted [color]. */
@Composable
internal fun TreeCount(text: String, color: Color) {
    Spacer(Modifier.width(NotekeaDimensions.SpacingS))
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}
