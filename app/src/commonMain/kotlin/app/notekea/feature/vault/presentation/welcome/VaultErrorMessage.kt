package app.notekea.feature.vault.presentation.welcome

import androidx.compose.runtime.Composable
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.files.displayPath
import app.notekea.feature.vault.domain.VaultError
import app.notekea.resources.Res
import app.notekea.resources.error_vault_creation_failed
import app.notekea.resources.error_vault_folder_exists
import app.notekea.resources.error_vault_folder_missing
import app.notekea.resources.error_vault_invalid_name
import app.notekea.resources.error_vault_permission_denied
import app.notekea.resources.error_vault_repository_address
import app.notekea.resources.error_vault_repository_failed
import app.notekea.resources.error_vault_repository_not_found
import app.notekea.resources.error_vault_repository_offline
import app.notekea.resources.error_vault_repository_refused
import app.notekea.resources.sync_error_another_notekea
import app.notekea.resources.sync_error_branch_taken
import app.notekea.resources.sync_error_busy
import app.notekea.resources.sync_error_files
import app.notekea.resources.sync_error_long_names
import app.notekea.resources.sync_error_no_branch
import app.notekea.resources.sync_error_not_secure
import app.notekea.resources.sync_error_same_names
import app.notekea.resources.sync_gone_connecting
import app.notekea.resources.sync_unreadable_banner
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun vaultErrorMessage(error: VaultError, platformConventions: PlatformConventions): String {
    val shown: (String) -> String = {
        displayPath(it, platformConventions)
    }

    return when (error) {
        is VaultError.CreationFailed -> {
            stringResource(Res.string.error_vault_creation_failed, shown(error.path))
        }

        is VaultError.FolderAlreadyExists -> {
            stringResource(Res.string.error_vault_folder_exists, shown(error.path))
        }

        is VaultError.FolderMissing -> {
            stringResource(Res.string.error_vault_folder_missing, shown(error.path))
        }

        VaultError.InvalidName -> {
            stringResource(Res.string.error_vault_invalid_name)
        }

        is VaultError.PermissionDenied -> {
            stringResource(Res.string.error_vault_permission_denied, shown(error.path))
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

        VaultError.RepositoryNotFound -> {
            stringResource(Res.string.error_vault_repository_not_found)
        }

        VaultError.RepositoryNotSecure -> {
            stringResource(Res.string.sync_error_not_secure)
        }

        VaultError.RepositoryBusy -> {
            stringResource(Res.string.sync_error_busy)
        }

        VaultError.RepositoryOpenTwice -> {
            stringResource(Res.string.sync_error_another_notekea)
        }

        is VaultError.RepositoryLongNames -> {
            stringResource(Res.string.sync_error_long_names, error.names.joinToString())
        }

        is VaultError.RepositoryFilesBlocked -> {
            stringResource(Res.string.sync_error_files)
        }

        is VaultError.RepositorySameNames -> {
            stringResource(Res.string.sync_error_same_names, error.names.joinToString())
        }

        is VaultError.RepositoryFolderUnreadable -> {
            stringResource(Res.string.sync_unreadable_banner, error.folder)
        }

        VaultError.RepositoryNotesGone -> {
            stringResource(Res.string.sync_gone_connecting)
        }

        VaultError.RepositoryNoBranch -> {
            stringResource(Res.string.sync_error_no_branch)
        }

        is VaultError.RepositoryBranchTaken -> {
            stringResource(Res.string.sync_error_branch_taken, error.current, error.taken)
        }

        is VaultError.RepositoryFailed -> {
            stringResource(Res.string.error_vault_repository_failed)
        }
    }
}
