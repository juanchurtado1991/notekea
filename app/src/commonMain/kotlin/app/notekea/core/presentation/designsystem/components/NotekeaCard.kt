package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

@Composable
fun NotekeaCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier,
        MaterialTheme.shapes.medium,
        colors.surface,
        colors.onSurface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outline)
    ) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingXs),
            content = content
        )
    }
}
