package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.components.fields.NotekeaFieldLabel
import app.notekea.core.presentation.designsystem.components.fields.NotekeaLabeledTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.welcome_import_address_label
import app.notekea.resources.welcome_import_address_placeholder
import app.notekea.resources.welcome_import_busy
import app.notekea.resources.welcome_import_confirm
import app.notekea.resources.welcome_import_name_label
import app.notekea.resources.welcome_import_summary
import app.notekea.resources.welcome_import_title
import app.notekea.resources.welcome_import_token_hint
import app.notekea.resources.welcome_import_token_label
import app.notekea.resources.welcome_new_vault_location_label
import app.notekea.vault.domain.VaultError
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 520

/**
 * Inline "Import from a repository" panel: the repository's address, the token
 * a private one needs, and the folder it is brought into, named after the repository. Each problem shows under the
 * field it is about; while it imports the fields wait and Cancel stops it. Enter imports and Esc cancels.
 */
@Composable
internal fun ImportVaultPanel(
    form: ImportVaultForm,
    platformConventions: PlatformConventions,
    onIntent: (WelcomeIntent) -> Unit,
    error: VaultError?,
    isBusy: Boolean = false
) {
    val addressFocus = remember { FocusRequester() }
    val onConfirm = { onIntent(WelcomeIntent.OnImportConfirm) }
    val onCancel = { onIntent(WelcomeIntent.OnImportCancel) }
    val place = ImportProblemPlace.of(error)

    val message = error?.let {
        vaultErrorMessage(it, platformConventions)
    }

    LaunchedEffect(Unit) { addressFocus.requestFocus() }

    NotekeaCard(Modifier.fillMaxWidth().cancelOnEscape(onCancel)) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingL),
            Arrangement.spacedBy(NotekeaDimensions.SpacingM)
        ) {
            Text(
                stringResource(Res.string.welcome_import_title),
                style = MaterialTheme.typography.titleMedium
            )

            NotekeaLabeledTextField(
                stringResource(Res.string.welcome_import_address_label),
                form.url,
                { onIntent(WelcomeIntent.OnImportUrlChange(it)) },
                Modifier.focusRequester(addressFocus),
                stringResource(Res.string.welcome_import_address_placeholder),
                message.takeIf { place == ImportProblemPlace.ADDRESS },
                onSubmit = onConfirm.takeIf { !isBusy }
            )

            NotekeaLabeledTextField(
                stringResource(Res.string.welcome_import_token_label),
                form.token,
                { onIntent(WelcomeIntent.OnImportTokenChange(it)) },
                placeholder = stringResource(Res.string.welcome_import_token_hint),
                errorText = message.takeIf { place == ImportProblemPlace.TOKEN },
                isSecret = true,
                onSubmit = onConfirm.takeIf { !isBusy }
            )

            NotekeaLabeledTextField(
                stringResource(Res.string.welcome_import_name_label),
                form.name,
                { onIntent(WelcomeIntent.OnImportNameChange(it)) },
                errorText = message.takeIf { place == ImportProblemPlace.NAME },
                onSubmit = onConfirm.takeIf { !isBusy }
            )

            ImportLocation(
                form,
                platformConventions,
                { onIntent(WelcomeIntent.OnImportLocationClick) },
                isBusy,
                message.takeIf { place == ImportProblemPlace.LOCATION }
            )

            PanelButtons(
                stringResource(Res.string.welcome_import_confirm),
                onCancel,
                onConfirm,
                isBusy
            ) {
                val busy = stringResource(Res.string.welcome_import_busy)
                NotekeaProgressIndicator(busy)

                NotekeaMutedText(
                    busy,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ImportLocation(
    form: ImportVaultForm,
    platformConventions: PlatformConventions,
    onChangeLocation: () -> Unit,
    isBusy: Boolean,
    errorText: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        NotekeaFieldLabel(stringResource(Res.string.welcome_new_vault_location_label))

        LocationRow(
            form.parentPath,
            platformConventions,
            onChangeLocation,
            !isBusy,
            errorText ?: stringResource(Res.string.welcome_import_summary),
            errorText != null
        )
    }
}

@Preview
@Composable
private fun ImportVaultPanelPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            ImportVaultPanel(
                WelcomePreviewData.importForm,
                WelcomePreviewData.platformConventions,
                {},
                VaultError.RepositoryRefused
            )
        }
    }
}
