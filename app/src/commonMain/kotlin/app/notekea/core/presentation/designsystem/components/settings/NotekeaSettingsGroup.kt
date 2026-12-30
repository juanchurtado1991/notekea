package app.notekea.core.presentation.designsystem.components.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/**
 * A group of settings as macOS draws them: an optional [header], an outlined box of rows with lines between, then
 * [footnote].
 */
@Composable
fun NotekeaSettingsGroup(
    rows: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    header: String? = null,
    footnote: String? = null
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier,
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        header?.let {
            Text(
                it,
                Modifier.padding(horizontal = NotekeaDimensions.SpacingM),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
        }

        Surface(
            Modifier.fillMaxWidth(),
            MaterialTheme.shapes.medium,
            colors.surface,
            border = BorderStroke(
                NotekeaDimensions.BorderWidth,
                colors.outlineVariant
            )
        ) {
            Column {
                rows.forEachIndexed { index, row ->
                    if (index > 0) {
                        Box(
                            Modifier
                                .padding(start = NotekeaDimensions.SpacingM)
                                .fillMaxWidth()
                                .height(height = NotekeaDimensions.BorderWidth)
                                .background(colors.outlineVariant)
                        )
                    }

                    row()
                }
            }
        }

        footnote?.let {
            Text(
                it,
                Modifier.padding(horizontal = NotekeaDimensions.SpacingM),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}
