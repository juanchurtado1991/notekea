package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

/**
 * Placeholder for an embedded note that cannot be shown, with [message] saying why; [isWarning] (a cyclic or too-deep
 * embed) shows a yellow bar.
 */
@Composable
fun NotekeaEmbedNotice(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val bar = if (isWarning) NotekeaColors.warning else colors.onSurfaceVariant

    NotekeaEmbedFrame(bar, modifier) {
        NoticeTitle(title)

        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )

        actionLabel?.let {
            NotekeaButton(
                it,
                onAction,
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    }
}

@Composable
private fun NoticeTitle(title: String) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            NotekeaIcons.Note,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            muted
        )

        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
