package app.notekea.sync.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * A vault as a Git repository (JGit on desktop). A conflict never stops a pull: the note keeps the remote's version
 * and ours is written beside it as "Note (conflict).md" (`ConflictCopies`), both committed. [token] is null for a
 * remote that needs none (a local one).
 */
interface GitRepository {
    /**
     * Makes the vault a repository of [remoteUrl] (a new one, or an existing one with that remote) and syncs it. [keep]
     * writes down, once all went through, that the vault syncs with it: stopped or failed before that, or there, the
     * vault goes back to how it was.
     */
    suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?,
        keep: suspend () -> Unit = {}
    ): Outcome<Unit, SyncError>

    /** Takes back a [connect] the app closed in the middle of, unless [remoteUrl], the one kept, is what it tried. */
    suspend fun takeBack(vaultPath: String, remoteUrl: String?)

    /** Commits every change of the vault but the files too large to sync. */
    suspend fun commitAll(vaultPath: String, message: String): Outcome<Unit, SyncError>

    suspend fun pull(vaultPath: String, token: String?): Outcome<Unit, SyncError>

    suspend fun push(vaultPath: String, token: String?): Outcome<Unit, SyncError>

    /**
     * Files commits left out for their size (over 100 MB, which no Git host takes) that the person was not told of;
     * kept with the repository.
     */
    suspend fun leftOut(vaultPath: String): List<RelativePath>

    /** The person read that [files] were left out: they are no longer in [leftOut]. */
    suspend fun acknowledgeLeftOut(vaultPath: String, files: List<RelativePath>)

    /** The files changed here and not on the remote: uncommitted, or in commits not pushed. */
    suspend fun pendingChanges(vaultPath: String): Int

    /** What a merge or a rebase cut short left to repair; null for a vault that is not in the middle of one. */
    suspend fun unfinished(vaultPath: String): UnfinishedSync?

    /** Ends the merge or the rebase cut short as [choice] says; a vault that is in none is left as it is. */
    suspend fun repair(vaultPath: String, choice: RepairChoice): Outcome<Unit, SyncError>

    /** The notes whose conflict copy waits beside them ([ConflictCopies]). */
    suspend fun conflicts(vaultPath: String): List<RelativePath>

    suspend fun resolve(
        vaultPath: String,
        note: RelativePath,
        choice: ConflictChoice
    ): Outcome<Unit, SyncError>
}
