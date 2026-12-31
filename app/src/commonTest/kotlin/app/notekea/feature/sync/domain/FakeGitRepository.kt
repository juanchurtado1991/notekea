package app.notekea.feature.sync.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class FakeGitRepository : GitRepository {
    val calls = mutableListOf<String>()
    val left = mutableListOf<String>()
    var connectError: SyncError? = null
    var tried: String? = null
    var commitError: SyncError? = null
    var pullError: SyncError? = null
    val pushErrors = ArrayDeque<SyncError>()
    var conflictsAfterPull: List<RelativePath> = emptyList()
    var pending = 0
    val pendingErrors = ArrayDeque<SyncError>()
    var waiting: List<RelativePath> = emptyList()
    private var conflicts: List<RelativePath> = emptyList()

    override suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?,
        keep: suspend () -> Unit
    ): Outcome<Unit, SyncError> {
        delay(1)
        calls += "connect $remoteUrl $token"

        connectError?.let {
            return Outcome.Failure(it)
        }

        return try {
            withContext(NonCancellable) { keep() }
            Outcome.Success(Unit)
        } catch (exception: IllegalStateException) {
            Outcome.Failure(SyncError.Failed(exception.message.orEmpty()))
        }
    }

    override suspend fun takeBack(vaultPath: String, remoteUrl: String?) {
        val tried = tried ?: return
        calls += if (tried == remoteUrl) "keep $tried" else "take back $tried"
        this.tried = null
    }

    override suspend fun commitAll(vaultPath: String, message: String): Outcome<Unit, SyncError> {
        delay(1)
        calls += "commit"
        return commitError?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
    }

    override suspend fun leftOut(vaultPath: String): List<RelativePath> = waiting

    override suspend fun acknowledgeLeftOut(vaultPath: String, files: List<RelativePath>) {
        waiting = waiting - files.toSet()
    }

    var keptHere: List<RelativePath> = emptyList()
    var unread: List<RelativePath> = emptyList()
    var privateNotes: Set<RelativePath> = emptySet()

    override suspend fun keptHere(vaultPath: String): List<RelativePath> = keptHere

    var shared: List<RelativePath> = emptyList()

    override suspend fun acknowledgeKeptHere(
        vaultPath: String,
        files: List<RelativePath>,
        isShared: Boolean
    ) {
        if (isShared) shared = files
        keptHere = keptHere - files.toSet()
    }

    override suspend fun unread(vaultPath: String): List<RelativePath> = unread

    override suspend fun isKeptHere(vaultPath: String, note: RelativePath): Boolean = note in privateNotes

    override suspend fun pull(vaultPath: String, token: String?): Outcome<Unit, SyncError> {
        delay(1)
        calls += "pull $token"

        pullError?.let {
            return Outcome.Failure(it)
        }

        conflicts = conflicts + conflictsAfterPull
        conflictsAfterPull = emptyList()

        return Outcome.Success(Unit)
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

    override suspend fun settleGone(
        vaultPath: String,
        notes: List<RelativePath>,
        choice: GoneChoice
    ): Outcome<Unit, SyncError> {
        calls += "settle gone ${notes.joinToString { it.value }} $choice"
        commitError = null
        return Outcome.Success(Unit)
    }

    override suspend fun leave(vaultPath: String) {
        left += vaultPath
    }

    override suspend fun pendingChanges(vaultPath: String): Outcome<Int, SyncError> {
        delay(1)
        return pendingErrors.removeFirstOrNull()?.let { Outcome.Failure(it) } ?: Outcome.Success(pending)
    }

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
