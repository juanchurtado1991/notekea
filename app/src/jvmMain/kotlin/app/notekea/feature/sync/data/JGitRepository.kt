package app.notekea.feature.sync.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.data.NoteLocks
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.ConflictCopies
import app.notekea.feature.sync.domain.GitRepository
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.UnfinishedSync
import co.touchlab.kermit.Logger
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Ref

/** Whatever changes the vault's files holds [locks], never while waiting for the network. */
class JGitRepository(
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks,
    private val removals: AppRemovals
) : GitRepository {
    private val hold = VaultHold()
    private val logger = Logger.withTag("Sync")

    override suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?,
        keep: suspend () -> Unit
    ): Outcome<Unit, SyncError> = git(vaultPath, isCreated = true) { git ->
        UnfinishedMerge.refuse(git.repository)
        JGitBranches.refuseDetached(git)

        val known = JGitBranches.remoteRefs(git)
        val start = JGitStart(git)
        val origin = JGitRemote(git, token)
        start.begin(origin.address)
        origin.pointTo(remoteUrl)
        var isConnected = false

        // A remote that fails leaves the vault and its current remote untouched, or its notes would be sent there.
        try {
            JGitCommit.all(git, removals, FIRST_MESSAGE)
            origin.fetch()

            locks.moving {
                JGitCommit.all(git, removals, JGitMerge.SAVED_MESSAGE)
                start.bringing()
                JGitBranches.followRemote(git)
                bringIn(git, start::saved)
                start.brought()
            }

            origin.push()

            // Git calls ignore cancellation: it is undone here or kept to the end.
            currentCoroutineContext().ensureActive()

            withContext(NonCancellable) {
                keep()
                start.end()
            }

            isConnected = true
        } finally {
            if (!isConnected) withContext(NonCancellable) { goBack(git, known) }
        }
    }

    override suspend fun takeBack(vaultPath: String, remoteUrl: String?) {
        // Any other repository is the person's own: nothing is written in it.
        if (hasLeft(vaultPath)) git(vaultPath, remoteUrl) {}
    }

    private suspend fun hasLeft(vaultPath: String): Boolean = opened(vaultPath) {
        JGitStart(it).isOpen || VaultMove(it).isCutShort || VaultMove(it).isBringingBack || JGitRepair(it).isCutShort
    }.valueOrNull() ?: false

    // One that fails stays open, so nothing syncs until all of it is back.
    private suspend fun goBack(git: Git, known: List<Ref>) {
        val start = JGitStart(git)
        val address = start.address

        locks.moving {
            VaultMove(git).undo()
            start.goBack()
        }

        val origin = JGitRemote(git)

        if (address != null && address != origin.address) {
            origin.pointTo(address)
            JGitBranches.rememberRemote(git, known)
        }

        start.end()
    }

    private suspend fun settleAttempt(git: Git, kept: String?) {
        val start = JGitStart(git)
        val isLeft = start.isOpen && (start.isGoingBack || !JGitRepair(git).isUnfinished)
        if (!isLeft) return

        val isKept = kept != null && kept == JGitRemote(git).address
        if (isKept && !start.isGoingBack) start.end() else goBack(git, emptyList())
    }

    // What cannot be finished does not stop what the person writes from being committed.
    private suspend fun finishMove(git: Git) {
        val repair = JGitRepair(git)
        if (repair.isCutShort) attempt { locks.moving { repair.resume() } }

        val move = VaultMove(git)
        if (move.isCutShort) locks.moving { move.finish() }
        if (move.isBringingBack && !repair.isUnfinished) attempt { locks.moving { bringBack(git) } }
    }

    private suspend fun attempt(action: suspend () -> Unit) = try {
        action()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (exception: Exception) {
        logger.w { "What an earlier sync left could not be finished: ${exception::class.simpleName}" }
    }

    override suspend fun commitAll(vaultPath: String, message: String): Outcome<Unit, SyncError> = git(vaultPath) {
        JGitCommit.all(it, removals, message)
    }

    override suspend fun pull(vaultPath: String, token: String?): Outcome<Unit, SyncError> = git(vaultPath) {
        JGitRemote(it, token).fetch()
        locks.moving { bringIn(it) }
    }

    override suspend fun push(
        vaultPath: String,
        token: String?
    ): Outcome<Unit, SyncError> = git(vaultPath) { JGitRemote(it, token).push() }

    override suspend fun leftOut(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        waiting(vaultPath, PathNotice.TOO_LARGE)
    }

    override suspend fun keptHere(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        waiting(vaultPath, PathNotice.KEPT_HERE)
    }

    override suspend fun unread(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        waiting(vaultPath, PathNotice.UNREAD)
    }

    private fun waiting(vaultPath: String, notice: PathNotice): List<RelativePath> = notice
        .waiting(File(vaultPath, Constants.DOT_GIT))
        .map { RelativePath(it) }

    override suspend fun acknowledgeLeftOut(
        vaultPath: String,
        files: List<RelativePath>
    ) = withContext(dispatchers.io) {
        PathNotice.TOO_LARGE.told(File(vaultPath, Constants.DOT_GIT), files.map { it.value })
    }

    override suspend fun acknowledgeKeptHere(
        vaultPath: String,
        files: List<RelativePath>
    ) = withContext(dispatchers.io) {
        PathNotice.KEPT_HERE.told(File(vaultPath, Constants.DOT_GIT), files.map { it.value })
    }

    override suspend fun pendingChanges(vaultPath: String): Int =
        git(vaultPath) { JGitPending.of(it) }.valueOrNull() ?: 0

    override suspend fun unfinished(vaultPath: String): UnfinishedSync? = (
        git(vaultPath) { JGitRepair(it).unfinished() }
    ).valueOrNull()

    override suspend fun repair(vaultPath: String, choice: RepairChoice): Outcome<Unit, SyncError> = git(vaultPath) {
        locks.moving { JGitRepair(git = it).repair(choice) }
    }

    override suspend fun settleGone(
        vaultPath: String,
        notes: List<RelativePath>,
        choice: GoneChoice
    ): Outcome<Unit, SyncError> = git(vaultPath) { git ->
        UnfinishedMerge.refuse(git.repository)

        when (choice) {
            GoneChoice.BRING_BACK -> {
                locks.moving { bringBack(git) }
            }

            GoneChoice.DELETE -> {
                JGitCommit.all(git, removals, DELETED_MESSAGE, notes.mapTo(mutableSetOf()) { it.value })
            }
        }
    }

    // Every one lost by now, not only those the question named: alone in the next commit, it would be a deletion.
    private fun bringBack(git: Git) {
        val made = removals.of(git.repository.workTree.path)
        val lost = MissingNotes(git, made).lostOf(VaultFiles.statusOf(git))
        VaultMove(git).bringBack(lost)
    }

    // A note half moved goes back to the vault now, as nothing would look for it later.
    override suspend fun leave(vaultPath: String) {
        if (hasLeft(vaultPath)) git(vaultPath) {}
        withContext(dispatchers.io) { removals.unfollow(vaultPath) }
    }

    override suspend fun conflicts(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        val root = File(vaultPath)
        if (!root.isDirectory) return@withContext emptyList()

        // Skips hidden folders: a note beside its copy in .trash would be a conflict nothing settles.
        val files = root
            .walkTopDown()
            .onEnter {
                it == root || !it.name.startsWith(HIDDEN_PREFIX)
            }.filter {
                it.isFile && !it.name.startsWith(HIDDEN_PREFIX)
            }.mapTo(mutableSetOf()) { RelativePath(it.relativeTo(root).invariantSeparatorsPath) }

        files.filter { ConflictCopies.copyOf(it) in files }.sortedBy { it.value }
    }

    override suspend fun isKeptHere(vaultPath: String, note: RelativePath): Boolean =
        opened(vaultPath) { NeverShared(it).has(ConflictCopies.copyOf(note).value) }.valueOrNull() ?: false

    override suspend fun resolve(
        vaultPath: String,
        note: RelativePath,
        choice: ConflictChoice
    ): Outcome<Unit, SyncError> = git(vaultPath) { git ->
        UnfinishedMerge.refuse(git.repository)

        locks.moving {
            // What the note holds now is in the history before it is replaced.
            JGitCommit.all(git, removals, JGitMerge.SAVED_MESSAGE)
            ConflictSettling(git).settle(note, choice)
        }

        JGitCommit.all(git, removals, "$RESOLVED_MESSAGE ${note.nameWithoutExtension}")
    }

    private suspend fun <T> git(
        vaultPath: String,
        kept: String? = null,
        isCreated: Boolean = false,
        block: suspend (Git) -> T
    ): Outcome<T, SyncError> = opened(vaultPath, isCreated) {
        hold.holding(File(vaultPath)) {
            JGitExclude.ensure(it, NeverShared.ALWAYS)
            removals.follow(vaultPath)
            keepSyncable(it)
            settleAttempt(it, kept)
            finishMove(it)
            block(it)
        }
    }

    private suspend fun <T> opened(
        vaultPath: String,
        isCreated: Boolean = false,
        block: suspend (Git) -> T
    ): Outcome<T, SyncError> = withContext(dispatchers.io) {
        try {
            val folder = File(vaultPath)
            JGitSettings.use()

            val isRepository = File(folder, Constants.DOT_GIT).isDirectory

            val git = when {
                isRepository -> {
                    Git.open(folder)
                }

                isCreated -> {
                    Git
                        .init()
                        .setDirectory(folder)
                        .setInitialBranch(MAIN)
                        .call()
                }

                else -> {
                    return@withContext Outcome.Failure(NOT_A_REPOSITORY)
                }
            }

            git.use { Outcome.Success(block(it)) }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            Outcome.Failure(JGitErrors.of(exception))
        }
    }

    private fun bringIn(git: Git, onSaved: () -> Unit = {}) {
        val theirs = git.repository.resolve(JGitBranches.REMOTE_REFS + git.repository.branch) ?: return

        val merge = JGitMerge(git) {
            JGitCommit.all(git, removals, it)
            onSaved()
        }

        merge.bring(theirs)
    }

    // Notes stay byte for byte, and commit signing is off as nothing here can sign.
    private fun keepSyncable(git: Git) {
        val config = git.repository.config
        val areLineEndsKept = config.getString(CORE, null, AUTO_CRLF) == FALSE
        val isSigned = (config.getString(COMMIT, null, GPG_SIGN) ?: FALSE) != FALSE
        if (areLineEndsKept && !isSigned) return

        config.setString(CORE, null, AUTO_CRLF, FALSE)
        if (isSigned) config.setString(COMMIT, null, GPG_SIGN, FALSE)
        config.save()
    }

    private companion object {
        const val MAIN = "main"
        const val CORE = "core"
        const val AUTO_CRLF = "autocrlf"
        const val COMMIT = "commit"
        const val GPG_SIGN = "gpgsign"
        const val FALSE = "false"
        const val HIDDEN_PREFIX = "."
        const val FIRST_MESSAGE = "Notekea: the vault before its first sync"
        const val RESOLVED_MESSAGE = "Notekea: settled the conflict of"
        const val DELETED_MESSAGE = "Notekea: deleted here"
        val NOT_A_REPOSITORY = SyncError.Failed("This vault is not a Git repository yet")
    }
}
