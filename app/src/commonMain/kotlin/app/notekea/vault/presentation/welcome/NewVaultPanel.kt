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
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.components.fields.NotekeaFieldLabel
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.displayPath
import app.notekea.resources.Res
import app.notekea.resources.welcome_busy
import app.notekea.resources.welcome_new_vault_confirm
import app.notekea.resources.welcome_new_vault_default_name
import app.notekea.resources.welcome_new_vault_location_label
import app.notekea.resources.welcome_new_vault_name_label
import app.notekea.resources.welcome_new_vault_summary
import app.notekea.resources.welcome_new_vault_title
import app.notekea.vault.domain.VaultError
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_INVALID_NAME = "a/b"
private const val PREVIEW_WIDTH_DP = 520
private const val UNIX_SEPARATOR = "/"
private const val WINDOWS_SEPARATOR = "\\"

/**
 * Inline "Create a new vault" panel: a suggested name and location, so a first-time user only has to press "Create
 * vault", and a sentence saying exactly which folder will be created. The name field takes focus when the panel opens,
 * Enter creates and Esc cancels; errors appear under the field they are about.
 */
@Composable
internal fun NewVaultPanel(
    form: NewVaultForm,
    platformConventions: PlatformConventions,
    onNameChange: (String) -> Unit,
    onChangeLocation: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    error: VaultError?,
    isBusy: Boolean = false
) {
    val nameFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { nameFocus.requestFocus() }

    NotekeaCard(Modifier.fillMaxWidth().cancelOnEscape(onCancel)) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingL),
            Arrangement.spacedBy(NotekeaDimensions.SpacingM)
        ) {
            Text(
                stringResource(Res.string.welcome_new_vault_title),
                style = MaterialTheme.typography.titleMedium
            )

            NameField(
                form.name,
                platformConventions,
                nameFocus,
                onNameChange,
                error?.takeIf { isAboutName(it) },
                onConfirm.takeIf { !isBusy }
            )

            NotekeaFieldLabel(
                stringResource(Res.string.welcome_new_vault_location_label)
            )

            val locationError = error?.takeUnless { isAboutName(it) }

            LocationRow(
                form.parentPath,
                platformConventions,
                onChangeLocation,
                !isBusy,
                locationError?.let {
                    vaultErrorMessage(it, platformConventions)
                }
                    ?: stringResource(
                        Res.string.welcome_new_vault_summary,
                        newFolderPath(form, platformConventions)
                    ),
                locationError != null
            )

            PanelButtons(
                stringResource(Res.string.welcome_new_vault_confirm),
                onCancel,
                onConfirm,
                isBusy
            ) {
                NotekeaProgressIndicator(
                    stringResource(Res.string.welcome_busy)
                )
            }
        }
    }
}

@Composable
private fun NameField(
    name: String,
    platformConventions: PlatformConventions,
    focusRequester: FocusRequester,
    onNameChange: (String) -> Unit,
    error: VaultError?,
    onSubmit: (() -> Unit)?
) {
    NotekeaFieldLabel(stringResource(Res.string.welcome_new_vault_name_label))

    NotekeaTextField(
        name,
        onNameChange,
        Modifier.fillMaxWidth().focusRequester(focusRequester),
        stringResource(Res.string.welcome_new_vault_default_name),
        errorText = error?.let {
            vaultErrorMessage(it, platformConventions)
        },
        onSubmit = onSubmit
    )
}

private fun isAboutName(error: VaultError): Boolean =
    error is VaultError.InvalidName || error is VaultError.FolderAlreadyExists

private fun newFolderPath(form: NewVaultForm, platformConventions: PlatformConventions): String {
    val isWindows = platformConventions.operatingSystem == OperatingSystem.WINDOWS
    val separator = if (isWindows) WINDOWS_SEPARATOR else UNIX_SEPARATOR
    val folder = form.parentPath.removeSuffix(suffix = separator) + separator + form.name.trim()
    return displayPath(folder, platformConventions)
}

@Preview
@Composable
private fun NewVaultPanelPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NewVaultPanel(
                WelcomePreviewData.newVaultForm,
                WelcomePreviewData.platformConventions,
                {},
                {},
                {},
                {},
                null
            )
        }
    }
}

@Preview
@Composable
private fun NewVaultPanelInvalidNamePreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NewVaultPanel(
                WelcomePreviewData.newVaultForm.copy(PREVIEW_INVALID_NAME),
                WelcomePreviewData.platformConventions,
                {},
                {},
                {},
                {},
                VaultError.InvalidName
            )
        }
    }
}

@Preview
@Composable
private fun NewVaultPanelBusyPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NewVaultPanel(
                WelcomePreviewData.newVaultForm,
                WelcomePreviewData.platformConventions,
                {},
                {},
                {},
                {},
                null,
                true
            )
        }
    }
}
