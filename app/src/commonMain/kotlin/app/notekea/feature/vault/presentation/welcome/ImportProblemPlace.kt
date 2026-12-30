package app.notekea.feature.vault.presentation.welcome

import app.notekea.feature.vault.domain.VaultError

internal enum class ImportProblemPlace {
    ADDRESS,
    TOKEN,
    NAME,
    LOCATION;

    companion object {
        fun of(error: VaultError?): ImportProblemPlace? = when (error) {
            null -> null

            VaultError.RepositoryBadAddress,
            VaultError.RepositoryOffline,
            VaultError.RepositoryNotFound,
            VaultError.RepositoryNotSecure,
            is VaultError.RepositorySameNames,
            is VaultError.RepositoryLongNames,
            is VaultError.RepositoryFailed -> ADDRESS

            VaultError.RepositoryRefused -> TOKEN

            VaultError.InvalidName, is VaultError.FolderAlreadyExists -> NAME

            is VaultError.CreationFailed,
            is VaultError.FolderMissing,
            is VaultError.PermissionDenied,
            VaultError.RepositoryBusy,
            VaultError.RepositoryOpenTwice,
            is VaultError.RepositoryFolderUnreadable,
            VaultError.RepositoryNotesGone,
            VaultError.RepositoryNoBranch,
            is VaultError.RepositoryBranchTaken,
            is VaultError.RepositoryFilesBlocked -> LOCATION
        }
    }
}
