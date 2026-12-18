package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val BADGE_DP = 44
private const val BADGE_ALPHA = 0.14f

/**
 * A panel's message in its middle, in place of what it cannot show yet: [icon] on a soft disc of the theme's color,
 * [title], [message] and, with an [actionLabel], the button that does something about it ([onAction]).
 */
@Composable
fun NotekeaBadgeNotice(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxSize().padding(all = NotekeaDimensions.SpacingL),
        verticalArrangement = Arrangement.spacedBy(
            space = NotekeaDimensions.SpacingM,
            alignment = Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Badge(icon = icon)

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        actionLabel?.let { NotekeaButton(text = it, onClick = onAction) }
    }
}

/** The notice's icon on a soft disc of the theme's color. */
@Composable
private fun Badge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(size = BADGE_DP.dp)
            .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = BADGE_ALPHA),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Preview
@Composable
private fun NotekeaBadgeNoticePreview() {
    NotekeaPreviewThemes {
        NotekeaBadgeNotice(
            icon = NotekeaIcons.ChatModel,
            title = "No AI model yet",
            message = "Download a model in Settings to chat with your notes.",
            modifier = Modifier.size(300.dp, 260.dp),
            actionLabel = "Choose a model"
        )
    }
}
