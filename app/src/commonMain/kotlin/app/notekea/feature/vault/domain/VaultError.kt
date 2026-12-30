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

    data object RepositoryFailed : VaultError
}
