package app.notekea.vault.presentation.welcome

import androidx.compose.runtime.Composable
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.platform.displayPath
import app.notekea.resources.Res
import app.notekea.resources.error_vault_creation_failed
import app.notekea.resources.error_vault_folder_exists
import app.notekea.resources.error_vault_folder_missing
import app.notekea.resources.error_vault_invalid_name
import app.notekea.resources.error_vault_permission_denied
import app.notekea.resources.error_vault_repository_address
import app.notekea.resources.error_vault_repository_failed
import app.notekea.resources.error_vault_repository_offline
import app.notekea.resources.error_vault_repository_refused
import app.notekea.vault.domain.VaultError
import org.jetbrains.compose.resources.stringResource

/** A [VaultError] in plain language, with its folder written the way users read paths (`~/Notes`). */
@Composable
internal fun vaultErrorMessage(
    error: VaultError,
    platformConventions: PlatformConventions
): String {
    val shown: (String) -> String = {
        displayPath(it, platformConventions)
    }

    return when (error) {
        is VaultError.CreationFailed -> {
            stringResource(
                Res.string.error_vault_creation_failed,
                shown(error.path)
            )
        }

        is VaultError.FolderAlreadyExists -> {
            stringResource(
                Res.string.error_vault_folder_exists,
                shown(error.path)
            )
        }

        is VaultError.FolderMissing -> {
            stringResource(
                Res.string.error_vault_folder_missing,
                shown(error.path)
            )
        }

        VaultError.InvalidName -> {
            stringResource(Res.string.error_vault_invalid_name)
        }

        is VaultError.PermissionDenied -> {
            stringResource(
                Res.string.error_vault_permission_denied,
                shown(error.path)
            )
        }

        VaultError.RepositoryBadAddress -> {
            stringResource(Res.string.error_vault_repository_address)
        }

        VaultError.RepositoryRefused -> {
            stringResource(Res.string.error_vault_repository_refused)
        }

        VaultError.RepositoryOffline -> {
            stringResource(Res.string.error_vault_repository_offline)
        }

        is VaultError.RepositoryFailed -> {
            stringResource(Res.string.error_vault_repository_failed, error.message)
        }
    }
}
