package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.llm.nameResource
import org.jetbrains.compose.resources.stringResource

/** The model in use under the question field ("Compact"). */
@Composable
internal fun ChatModelLabel(tier: ModelSize, modifier: Modifier = Modifier) {
    Text(
        stringResource(tier.nameResource),
        modifier.padding(NotekeaDimensions.SpacingXs),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
