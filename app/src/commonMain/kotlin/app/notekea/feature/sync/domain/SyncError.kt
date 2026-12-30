package app.notekea.feature.sync.domain

sealed interface SyncError {
    data object AuthFailed : SyncError

    data object Offline : SyncError

    data object BadAddress : SyncError

    data object NotFound : SyncError

    data object NotSecure : SyncError

    data object Busy : SyncError

    data object FilesBlocked : SyncError

    data object Interrupted : SyncError

    /** Names this computer takes as one, which would overwrite each other. */
    data class SameNames(val names: List<String>) : SyncError

    /** The remote answered and did not take the push; `message` is what it said. */
    data class Refused(val message: String) : SyncError

    data class Failed(val message: String) : SyncError
}
