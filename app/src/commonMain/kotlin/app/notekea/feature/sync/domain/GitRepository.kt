package app.notekea.feature.sync.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath

/** A conflict never stops a pull: the remote's version stays, ours is written beside it, both committed. */
interface GitRepository {
    /** `keep` records the remote once all succeeded; stopped or failed before that, the vault is restored. */
    suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?,
        keep: suspend () -> Unit = {}
    ): Outcome<Unit, SyncError>

    suspend fun takeBack(vaultPath: String, remoteUrl: String?)

    suspend fun commitAll(vaultPath: String, message: String): Outcome<Unit, SyncError>

    suspend fun pull(vaultPath: String, token: String?): Outcome<Unit, SyncError>

    suspend fun push(vaultPath: String, token: String?): Outcome<Unit, SyncError>

    suspend fun leftOut(vaultPath: String): List<RelativePath>

    suspend fun acknowledgeLeftOut(vaultPath: String, files: List<RelativePath>)

    /** What the vault's rules left out until they changed; it stays on this computer. */
    suspend fun keptHere(vaultPath: String): List<RelativePath>

    /** [isShared] when the person wants them synced from now on. */
    suspend fun acknowledgeKeptHere(
        vaultPath: String,
        files: List<RelativePath>,
        isShared: Boolean
    )

    /** Files the last commit could not read: it holds them as they last were. */
    suspend fun unread(vaultPath: String): List<RelativePath>

    suspend fun pendingChanges(vaultPath: String): Outcome<Int, SyncError>

    suspend fun unfinished(vaultPath: String): UnfinishedSync?

    suspend fun repair(vaultPath: String, choice: RepairChoice): Outcome<Unit, SyncError>

    suspend fun settleGone(
        vaultPath: String,
        notes: List<RelativePath>,
        choice: GoneChoice
    ): Outcome<Unit, SyncError>

    /** The vault no longer syncs. */
    suspend fun leave(vaultPath: String)

    suspend fun conflicts(vaultPath: String): List<RelativePath>

    /** Whether our version of a note in conflict was never shared. */
    suspend fun isKeptHere(vaultPath: String, note: RelativePath): Boolean

    suspend fun resolve(
        vaultPath: String,
        note: RelativePath,
        choice: ConflictChoice
    ): Outcome<Unit, SyncError>
}
