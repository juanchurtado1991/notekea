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

    /** Git has it half way through something, in a way Notekea does not know whole. */
    data object LeftByGit : SyncError

    /** A worktree or a submodule: its history is in another repository. */
    data object LinkedCopy : SyncError

    /** Another Notekea has this vault open, and works in it now. */
    data object AnotherNotekea : SyncError

    /** Longer than this computer's disk takes. */
    data class LongNames(val names: List<String>) : SyncError

    /** Names this computer takes as one, which would overwrite each other. */
    data class SameNames(val names: List<String>) : SyncError

    /** The remote answered and did not take the push; `message` is what it said. */
    data class Refused(val message: String) : SyncError

    data class FolderUnreadable(val folder: RelativePath) : SyncError

    data class NotesGone(val notes: List<RelativePath>) : SyncError

    /** The vault's repository is on a commit, not on a branch. */
    data object NoBranch : SyncError

    /** The vault is on [current], and has another branch called as the remote's, [taken]. */
    data class BranchTaken(val current: String, val taken: String) : SyncError

    data class Failed(val message: String) : SyncError
}
