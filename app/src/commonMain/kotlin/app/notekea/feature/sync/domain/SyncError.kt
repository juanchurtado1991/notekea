package app.notekea.feature.sync.domain

sealed interface SyncError {
    data object AuthFailed : SyncError

    data object Offline : SyncError

    data object BadAddress : SyncError

    data object Interrupted : SyncError

    data class Failed(val message: String) : SyncError
}
