package app.notekea.core.designsystem.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.notekea.core.designsystem.theme.NotekeaDimensions

@Composable
internal fun TreeCount(text: String, color: Color) {
    Spacer(Modifier.width(NotekeaDimensions.SpacingS))
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}
