package app.notekea.feature.sync.domain

import app.notekea.core.common.files.RelativePath

sealed interface SyncError {
    data object AuthFailed : SyncError

    data object Offline : SyncError

    data object BadAddress : SyncError

    data object Interrupted : SyncError

    data class FolderUnreadable(val folder: RelativePath) : SyncError

    data class NotesGone(val notes: List<RelativePath>) : SyncError

    data class Failed(val message: String) : SyncError
}
