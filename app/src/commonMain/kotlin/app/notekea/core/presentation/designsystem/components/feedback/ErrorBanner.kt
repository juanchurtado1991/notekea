package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.error_banner_dismiss
import org.jetbrains.compose.resources.stringResource

private const val STACKED_BELOW_DP = 360

/**
 * Inline error that keeps the content around it visible; narrower than [STACKED_BELOW_DP], its buttons move below the
 * message.
 */
@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth().border(
            NotekeaDimensions.BorderWidth,
            colors.error,
            MaterialTheme.shapes.small
        ),
        MaterialTheme.shapes.small,
        colors.surface,
        colors.error
    ) {
        BoxWithConstraints(
            Modifier.padding(
                NotekeaDimensions.SpacingM,
                NotekeaDimensions.SpacingS
            )
        ) {
            val buttons: @Composable () -> Unit = {
                BannerButtons(onDismiss, action)
            }

            if (maxWidth < STACKED_BELOW_DP.dp) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
                ) {
                    BannerMessage(message, Modifier)

                    if (action != null || onDismiss != null) {
                        Row(Modifier.align(Alignment.End)) { buttons() }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BannerMessage(
                        message,
                        Modifier.weight(1f)
                    )

                    buttons()
                }
            }
        }
    }
}

@Composable
private fun BannerMessage(message: String, modifier: Modifier) {
    Text(message, modifier, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun BannerButtons(onDismiss: (() -> Unit)?, action: (@Composable () -> Unit)?) {
    action?.invoke()

    onDismiss?.let {
        NotekeaButton(
            stringResource(Res.string.error_banner_dismiss),
            it,
            style = NotekeaButtonStyle.TEXT
        )
    }
}
