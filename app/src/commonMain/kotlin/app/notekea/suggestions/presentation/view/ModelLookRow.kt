package app.notekea.suggestions.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.suggestions_model_about
import app.notekea.resources.suggestions_model_failed
import app.notekea.resources.suggestions_model_look
import app.notekea.resources.suggestions_model_looking
import app.notekea.resources.suggestions_model_none
import app.notekea.suggestions.presentation.ModelLook
import org.jetbrains.compose.resources.stringResource

/**
 * Look deeper with the model: what it checks, and the button the person asks it with ([onLook]); nothing goes to the
 * model unless asked (`docs/suggestions.md`). While it looks, and when it could not, it says so.
 */
@Composable
internal fun ModelLookRow(look: ModelLook, onLook: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        Text(
            text = stringResource(resource = Res.string.suggestions_model_about),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (look == ModelLook.LOOKING) {
            Text(
                text = stringResource(resource = Res.string.suggestions_model_looking),
                style = MaterialTheme.typography.bodySmall
            )

            return@Column
        }

        NotekeaButton(
            text = stringResource(resource = Res.string.suggestions_model_look),
            onClick = onLook,
            style = NotekeaButtonStyle.SECONDARY
        )

        val notice = when (look) {
            ModelLook.NO_MODEL -> Res.string.suggestions_model_none
            ModelLook.FAILED -> Res.string.suggestions_model_failed
            else -> null
        }

        notice?.let {
            Text(
                text = stringResource(resource = it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Preview
@Composable
private fun ModelLookRowPreview() {
    NotekeaPreviewThemes { ModelLookRow(look = ModelLook.NO_MODEL, onLook = {}) }
}
