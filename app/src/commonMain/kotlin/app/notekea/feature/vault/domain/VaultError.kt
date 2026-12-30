package app.notekea.feature.vault.domain

sealed interface VaultError {
    data class CreationFailed(val path: String) : VaultError

    data class FolderAlreadyExists(val path: String) : VaultError

    data class FolderMissing(val path: String) : VaultError

    data object InvalidName : VaultError

    data class PermissionDenied(val path: String) : VaultError

    data object RepositoryBadAddress : VaultError

    data object RepositoryRefused : VaultError

    data object RepositoryOffline : VaultError

    data object RepositoryNotFound : VaultError

    data object RepositoryNotSecure : VaultError

    data object RepositoryBusy : VaultError

    data object RepositoryOpenTwice : VaultError

    data class RepositoryLongNames(val names: List<String>) : VaultError

    data class RepositoryFilesBlocked(val message: String) : VaultError

    data class RepositorySameNames(val names: List<String>) : VaultError

    data class RepositoryFolderUnreadable(val folder: String) : VaultError

    data object RepositoryNotesGone : VaultError

    data object RepositoryNoBranch : VaultError

    data class RepositoryBranchTaken(val current: String, val taken: String) : VaultError

    /** `message` is what Git said. */
    data class RepositoryFailed(val message: String) : VaultError
}
