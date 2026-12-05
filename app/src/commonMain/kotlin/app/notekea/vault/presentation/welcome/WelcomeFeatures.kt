package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.welcome_feature_ai_title
import app.notekea.resources.welcome_feature_markdown_title
import app.notekea.resources.welcome_feature_obsidian_title
import app.notekea.resources.welcome_feature_private_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 420
private val FEATURES = listOf(
    NotekeaIcons.FeatureMarkdown to Res.string.welcome_feature_markdown_title,
    NotekeaIcons.FeatureObsidian to Res.string.welcome_feature_obsidian_title,
    NotekeaIcons.FeatureAi to Res.string.welcome_feature_ai_title,
    NotekeaIcons.FeaturePrivate to Res.string.welcome_feature_private_title
)

/** What Notekea is, a quiet list under the welcome screen's actions while there is no recent vault. */
@Composable
internal fun WelcomeFeatures(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        FEATURES.forEach { (icon, title) -> Feature(icon = icon, title = title) }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: StringResource) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.IconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = stringResource(resource = title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun WelcomeFeaturesPreview() {
    NotekeaPreviewThemes { WelcomeFeatures(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) }
}
