package app.notekea.suggestions.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.suggestions_tip_done
import app.notekea.resources.suggestions_tip_try
import app.notekea.suggestions.domain.Tip
import org.jetbrains.compose.resources.stringResource

/**
 * The tip of the day, quieter than a suggestion (no card): what it teaches, Try it ([onTry]) when something can be
 * opened for it, and Got it ([onDone]).
 */
@Composable
internal fun TipCard(
    tip: Tip,
    onTry: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = NotekeaIcons.Suggestions,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = stringResource(resource = titleOf(tip = tip)),
                modifier = Modifier.padding(start = NotekeaDimensions.SpacingS),
                style = MaterialTheme.typography.titleSmall
            )
        }

        Text(
            text = stringResource(resource = bodyOf(tip = tip)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
            if (tip.tryIt != null) {
                NotekeaButton(
                    text = stringResource(resource = Res.string.suggestions_tip_try),
                    onClick = onTry,
                    style = NotekeaButtonStyle.SECONDARY
                )
            }

            NotekeaButton(
                text = stringResource(resource = Res.string.suggestions_tip_done),
                onClick = onDone,
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

@Preview
@Composable
private fun TipCardPreview() {
    NotekeaPreviewThemes { TipCard(tip = Tip.LINK_NOTES, onTry = {}, onDone = {}) }
}
