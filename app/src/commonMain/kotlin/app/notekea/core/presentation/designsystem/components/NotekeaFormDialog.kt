package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** A [NotekeaDialog] with a [title], a muted [explanation] and [content] below, spaced as every such dialog is. */
@Composable
fun NotekeaFormDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    NotekeaDialog(onDismiss, modifier) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingL),
            Arrangement.spacedBy(NotekeaDimensions.SpacingM)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)

            explanation?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            content()
        }
    }
}
