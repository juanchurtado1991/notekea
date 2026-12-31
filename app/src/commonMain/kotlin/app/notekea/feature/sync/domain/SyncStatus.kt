package app.notekea.feature.sync.domain

import app.notekea.core.common.files.RelativePath

sealed interface SyncStatus {
    data object NotConfigured : SyncStatus

    data object Syncing : SyncStatus

    data object UpToDate : SyncStatus

    data class Pending(val changes: Int) : SyncStatus

    data object Offline : SyncStatus

    data object AuthFailed : SyncStatus

    /** Notes changed on both sides: each kept as on the remote, with ours beside it as "Note (conflict).md". */
    data class Conflict(val notes: List<RelativePath>) : SyncStatus

    data class Interrupted(val changedHere: List<RelativePath>) : SyncStatus

    /** Nothing is sent, as its notes would count as deleted. */
    data class FolderUnreadable(val folder: RelativePath) : SyncStatus

    /** Synced files that left the vault's folder without the app: nothing syncs until the person says what to do. */
    data class NotesGone(val notes: List<RelativePath>) : SyncStatus

    /** The rest is synced; on the other devices these are as they last were. */
    data class FilesUnread(val files: List<RelativePath>) : SyncStatus

    /** Whether every note is synced could not be read, so it is never said to be. */
    data class Unknown(val error: SyncError) : SyncStatus

    data class Failed(val error: SyncError) : SyncStatus
}
