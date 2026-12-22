package app.notekea.sync.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.delay

/**
 * A [GitRepository] that records what it was asked and answers as set: [pullError] and [pushErrors] fail those
 * steps (each push error once), [conflictsAfterPull] are left by the next pull, [pending] files wait to be pushed,
 * [waiting] were left out for their size and not told yet.
 */
class FakeGitRepository : GitRepository {
    val calls = mutableListOf<String>()
    var connectError: SyncError? = null
    var pullError: SyncError? = null
    val pushErrors = ArrayDeque<SyncError>()
    var conflictsAfterPull: List<RelativePath> = emptyList()
    var pending = 0
    var waiting: List<RelativePath> = emptyList()
    private var conflicts: List<RelativePath> = emptyList()

    override suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?
    ): Outcome<PullResult, SyncError> {
        delay(1)
        calls += "connect $remoteUrl $token"

        connectError?.let {
            return Outcome.Failure(it)
        }

        return Outcome.Success(
            PullResult(0, emptyList())
        )
    }

    override suspend fun commitAll(
        vaultPath: String,
        message: String
    ): Outcome<Boolean, SyncError> {
        delay(1)
        calls += "commit"
        return Outcome.Success(true)
    }

    override suspend fun leftOut(vaultPath: String): List<RelativePath> = waiting

    override suspend fun acknowledgeLeftOut(vaultPath: String, files: List<RelativePath>) {
        waiting = waiting - files.toSet()
    }

    override suspend fun pull(vaultPath: String, token: String?): Outcome<PullResult, SyncError> {
        delay(1)
        calls += "pull $token"

        pullError?.let {
            return Outcome.Failure(it)
        }

        conflicts = conflicts + conflictsAfterPull

        return Outcome
            .Success(
                value = PullResult(1, conflictsAfterPull)
            ).also { conflictsAfterPull = emptyList() }
    }

    override suspend fun push(vaultPath: String, token: String?): Outcome<Unit, SyncError> {
        delay(1)
        calls += "push"

        pushErrors.removeFirstOrNull()?.let {
            return Outcome.Failure(it)
        }

        pending = 0

        return Outcome.Success(Unit)
    }

    var unfinished: UnfinishedSync? = null
    var repairError: SyncError? = null
    var resolveError: SyncError? = null

    override suspend fun unfinished(vaultPath: String): UnfinishedSync? = unfinished

    override suspend fun repair(vaultPath: String, choice: RepairChoice): Outcome<Unit, SyncError> {
        calls += "repair $choice"

        repairError?.let {
            return Outcome.Failure(it)
        }

        unfinished = null

        return Outcome.Success(Unit)
    }

    override suspend fun pendingChanges(vaultPath: String): Int = pending

    override suspend fun conflicts(vaultPath: String): List<RelativePath> = conflicts

    override suspend fun resolve(
        vaultPath: String,
        note: RelativePath,
        choice: ConflictChoice
    ): Outcome<Unit, SyncError> {
        calls += "resolve ${note.value} $choice"

        resolveError?.let {
            return Outcome.Failure(it)
        }

        conflicts = conflicts - note

        return Outcome.Success(Unit)
    }
}
