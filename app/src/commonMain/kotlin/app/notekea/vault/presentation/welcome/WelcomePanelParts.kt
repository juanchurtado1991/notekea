package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaDialogButtons
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.displayPath
import app.notekea.resources.Res
import app.notekea.resources.welcome_new_vault_cancel
import app.notekea.resources.welcome_new_vault_change_location
import app.notekea.resources.welcome_new_vault_confirm
import app.notekea.resources.welcome_new_vault_summary
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 520

/** The folder a new or imported vault goes into, with Change; [summary] under it, in red when [isError]. */
@Composable
internal fun LocationRow(
    parentPath: String,
    platformConventions: PlatformConventions,
    onChangeLocation: () -> Unit,
    enabled: Boolean,
    summary: String,
    isError: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            displayPath(parentPath, platformConventions),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        NotekeaButton(
            stringResource(Res.string.welcome_new_vault_change_location),
            onChangeLocation,
            style = NotekeaButtonStyle.SECONDARY,
            enabled = enabled
        )
    }

    val colors = MaterialTheme.colorScheme

    Text(
        summary,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) colors.error else colors.onSurfaceVariant
    )
}

/**
 * Cancel and [confirm] in the platform's order, after [busy] while [isBusy]. Cancel stays live meanwhile: it is how a
 * slow import is stopped.
 */
@Composable
internal fun PanelButtons(
    confirm: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    isBusy: Boolean,
    busy: @Composable RowScope.() -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(
            NotekeaDimensions.SpacingS,
            Alignment.End
        ),
        Alignment.CenterVertically
    ) {
        if (isBusy) busy()

        NotekeaDialogButtons(
            listOf(
                {
                    NotekeaButton(
                        stringResource(Res.string.welcome_new_vault_cancel),
                        onCancel,
                        style = NotekeaButtonStyle.SECONDARY
                    )
                },
                { NotekeaButton(confirm, onConfirm, enabled = !isBusy) }
            )
        )
    }
}

internal fun Modifier.cancelOnEscape(onCancel: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    val isEscape = event.type == KeyEventType.KeyDown && event.key == Key.Escape
    if (isEscape) onCancel()
    isEscape
}

@Preview
@Composable
private fun LocationRowPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            LocationRow(
                WelcomePreviewData.newVaultForm.parentPath,
                WelcomePreviewData.platformConventions,
                {},
                true,
                stringResource(Res.string.welcome_new_vault_summary, WelcomePreviewData.newVaultForm.name),
                false
            )
        }
    }
}

@Preview
@Composable
private fun PanelButtonsPreview() {
    NotekeaPreviewThemes {
        PanelButtons(
            stringResource(Res.string.welcome_new_vault_confirm),
            {},
            {},
            false
        ) {}
    }
}
