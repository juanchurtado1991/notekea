package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** A dismissable informational notice (errors use [ErrorBanner]); screen readers read it when it appears. */
@Composable
fun NotekeaNotice(
    message: String,
    icon: ImageVector,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier
            .clip(shape = MaterialTheme.shapes.medium)
            .background(color = colors.primaryContainer)
            .padding(horizontal = NotekeaDimensions.SpacingM, vertical = NotekeaDimensions.SpacingS)
            .semantics { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            colors.primary
        )

        Text(
            message,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onPrimaryContainer
        )

        NotekeaButton(
            dismissLabel,
            onDismiss,
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}
