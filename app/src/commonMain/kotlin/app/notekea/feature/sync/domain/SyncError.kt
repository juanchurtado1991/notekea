package app.notekea.feature.sync.domain

import app.notekea.core.common.files.RelativePath

sealed interface SyncError {
    data object AuthFailed : SyncError

    data object Offline : SyncError

    data object BadAddress : SyncError

    data object NotFound : SyncError

    data object NotSecure : SyncError

    data object Busy : SyncError

    /** `message` names the file and why. */
    data class FilesBlocked(val message: String) : SyncError

    data object Interrupted : SyncError

    /** Names this computer takes as one, which would overwrite each other. */
    data class SameNames(val names: List<String>) : SyncError

    /** The remote answered and did not take the push; `message` is what it said. */
    data class Refused(val message: String) : SyncError

    data class FolderUnreadable(val folder: RelativePath) : SyncError

    data class NotesGone(val notes: List<RelativePath>) : SyncError

    data class Failed(val message: String) : SyncError
}
