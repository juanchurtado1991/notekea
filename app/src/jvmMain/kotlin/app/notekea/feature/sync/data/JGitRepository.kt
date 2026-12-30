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
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Ref
import org.eclipse.jgit.transport.CredentialsProvider
import org.eclipse.jgit.transport.RefSpec
import org.eclipse.jgit.transport.RemoteRefUpdate
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider

/** Whatever changes the vault's files holds [locks], never while waiting for the network. */
class JGitRepository(
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val locks: NoteLocks,
    private val removals: AppRemovals
) : GitRepository {
    override suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?,
        keep: suspend () -> Unit
    ): Outcome<Unit, SyncError> = git(vaultPath, isCreated = true) { git ->
        refuseUnfinished(git)
        JGitBranches.refuseDetached(git)

        val known = JGitBranches.remoteRefs(git)
        val start = JGitStart(git)
        start.begin(addressOf(git))
        pointTo(git, remoteUrl)
        var isConnected = false

        // A remote that fails leaves the vault and its current remote untouched, or its notes would be sent there.
        try {
            JGitCommit.all(git, removals, FIRST_MESSAGE)
            fetch(git, token)

            locks.moving {
                JGitCommit.all(git, removals, JGitMerge.SAVED_MESSAGE)
                start.bringing()
                JGitBranches.followRemote(git)
                bringIn(git, start::saved)
                start.brought()
            }

            pushIn(git, token)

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
        val isTried = opened(vaultPath) { JGitStart(it).isOpen }.valueOrNull() ?: false
        if (isTried) git(vaultPath, remoteUrl) {}
    }

    // One that fails stays open, so nothing syncs until all of it is back.
    private suspend fun goBack(git: Git, known: List<Ref>) {
        val start = JGitStart(git)
        val address = start.address

        locks.moving {
            VaultMove(git).undo()
            start.goBack()
        }

        if (address != null && address != addressOf(git)) {
            pointTo(git, address)
            JGitBranches.rememberRemote(git, known)
        }

        start.end()
    }

    private suspend fun settleAttempt(git: Git, kept: String?) {
        val start = JGitStart(git)
        val isLeft = start.isOpen && (start.isGoingBack || !JGitRepair(git).isUnfinished)
        if (!isLeft) return

        val isKept = kept != null && kept == addressOf(git)
        if (isKept && !start.isGoingBack) start.end() else goBack(git, emptyList())
    }

    private suspend fun finishMove(git: Git) {
        val move = VaultMove(git)
        if (move.isCutShort) locks.moving { move.finish() }
        if (move.isBringingBack && !JGitRepair(git).isUnfinished) locks.moving { bringBack(git) }
    }

    private fun addressOf(git: Git): String? = git.repository.config.getString(REMOTE, ORIGIN, URL)

    private fun pointTo(git: Git, url: String) {
        if (addressOf(git) != url) JGitBranches.forgetRemote(git)
        val config = git.repository.config

        config.setString(REMOTE, ORIGIN, URL, url)
        config.setString(REMOTE, ORIGIN, FETCH, "+refs/heads/*:${JGitBranches.REMOTE_REFS}*")
        config.save()
    }

    override suspend fun commitAll(vaultPath: String, message: String): Outcome<Unit, SyncError> = git(vaultPath) {
        JGitCommit.all(it, removals, message)
    }

    override suspend fun pull(vaultPath: String, token: String?): Outcome<Unit, SyncError> = git(vaultPath) {
        fetch(it, token)
        locks.moving { bringIn(it) }
    }

    override suspend fun push(
        vaultPath: String,
        token: String?
    ): Outcome<Unit, SyncError> = git(vaultPath) { pushIn(it, token) }

    override suspend fun leftOut(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        LeftOutNotice
            .waiting(gitDir = File(vaultPath, Constants.DOT_GIT))
            .map { RelativePath(it) }
    }

    override suspend fun acknowledgeLeftOut(
        vaultPath: String,
        files: List<RelativePath>
    ) = withContext(dispatchers.io) {
        LeftOutNotice.told(File(vaultPath, Constants.DOT_GIT), files.map { it.value })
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
        refuseUnfinished(git)

        when (choice) {
            GoneChoice.BRING_BACK -> locks.moving { bringBack(git) }

            GoneChoice.DELETE -> JGitCommit.all(
                git,
                removals,
                DELETED_MESSAGE,
                notes.mapTo(mutableSetOf()) { it.value }
            )
        }
    }

    // Every one lost by now, not only those the question named: alone in the next commit, it would be a deletion.
    private fun bringBack(git: Git) {
        val made = removals.of(git.repository.workTree.path)
        val lost = MissingNotes(git, made).lostOf(VaultFiles.statusOf(git))
        VaultMove(git).bringBack(lost)
    }

    override suspend fun leave(vaultPath: String) = withContext(dispatchers.io) { removals.unfollow(vaultPath) }

    override suspend fun conflicts(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        val root = File(vaultPath)
        if (!root.isDirectory) return@withContext emptyList()

        // Skips hidden folders: a note beside its copy in .trash would be a conflict nothing settles.
        root
            .walkTopDown()
            .onEnter {
                it == root || !it.name.startsWith(HIDDEN_PREFIX)
            }.filter {
                it.isFile && !it.name.startsWith(HIDDEN_PREFIX)
            }.map { RelativePath(it.relativeTo(root).invariantSeparatorsPath) }
            .mapNotNull { ConflictCopies.noteOf(it) }
            .filter { File(vaultPath, it.value).isFile }
            .sortedBy { it.value }
            .toList()
    }

    override suspend fun resolve(
        vaultPath: String,
        note: RelativePath,
        choice: ConflictChoice
    ): Outcome<Unit, SyncError> = git(vaultPath) { git ->
        refuseUnfinished(git)

        locks.moving {
            // What the note holds now is in the history before it is replaced.
            JGitCommit.all(git, removals, JGitMerge.SAVED_MESSAGE)
            settle(vaultPath, note, choice)
        }

        JGitCommit.all(git, removals, "$RESOLVED_MESSAGE ${note.nameWithoutExtension}")
    }

    private fun settle(vaultPath: String, note: RelativePath, choice: ConflictChoice) {
        val copy = File(vaultPath, ConflictCopies.copyOf(note).value).toPath()
        val original = File(vaultPath, note.value).toPath()
        val aside = VaultAside(File(vaultPath))

        when (choice) {
            ConflictChoice.MINE -> {
                replace(original, copy, aside.freeFile(note.name).toPath())
            }

            ConflictChoice.THEIRS -> {
                Files.move(copy, aside.freeFile(copy.fileName.toString()).toPath())
            }

            ConflictChoice.BOTH -> {
                val wanted = File(vaultPath, ConflictCopies.mineOf(note).value)

                FreeFile.moveBeside(copy.toFile(), wanted)
            }
        }
    }

    // The note itself goes to the trash, with whatever another program saves in it until then.
    private fun replace(note: Path, copy: Path, trashed: Path) {
        Files.move(note, trashed)

        try {
            Files.move(copy, note)
        } catch (exception: IOException) {
            if (!Files.exists(note)) Files.move(trashed, note)
            throw exception
        }
    }

    private suspend fun <T> git(
        vaultPath: String,
        kept: String? = null,
        isCreated: Boolean = false,
        block: suspend (Git) -> T
    ): Outcome<T, SyncError> = opened(vaultPath, isCreated) {
        StaleLocks.clear(File(vaultPath), clock.now())

        JGitExclude.ensure(it, EXCLUDED)
        removals.follow(vaultPath)
        keepSyncable(it)
        settleAttempt(it, kept)
        finishMove(it)
        block(it)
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

    // Mid-merge notes may hold conflict marks a commit would send to every device.
    private fun refuseUnfinished(git: Git) {
        check(!JGitRepair(git).isUnfinished) { INTERRUPTED }
    }

    private fun fetch(git: Git, token: String?) {
        git
            .fetch()
            .setRemote(ORIGIN)
            // A branch the remote no longer has must not count as holding our commits.
            .setRemoveDeletedRefs(true)
            // A silent network must end the sync with an error, not hang it.
            .setTimeout(NETWORK_SECONDS)
            .setCredentialsProvider(credentialsOf(token))
            .call()
    }

    private fun bringIn(git: Git, onSaved: () -> Unit = {}) {
        val theirs = git.repository.resolve(JGitBranches.REMOTE_REFS + git.repository.branch) ?: return

        val merge = JGitMerge(git) {
            JGitCommit.all(git, removals, it)
            onSaved()
        }

        merge.bring(theirs)
    }

    private fun pushIn(git: Git, token: String?) {
        val head = git.repository.resolve(JGitMerge.HEAD) ?: return
        val branch = git.repository.branch

        // With nothing to push, no write is asked, so a read-only repository still connects.
        val isUpToDate = head == git.repository.resolve(JGitBranches.REMOTE_REFS + branch)

        if (isUpToDate) {
            return track(git, branch)
        }

        val results = git
            .push()
            .setRemote(ORIGIN)
            .setTimeout(NETWORK_SECONDS)
            .setRefSpecs(RefSpec("refs/heads/$branch:refs/heads/$branch"))
            .setCredentialsProvider(credentialsOf(token))
            .call()

        val refused = results.flatMap { it.remoteUpdates }.firstOrNull {
            it.status != RemoteRefUpdate.Status.OK && it.status != RemoteRefUpdate.Status.UP_TO_DATE
        }

        if (refused != null) {
            throw PushRefusedException(refused.status, refused.message, results.joinToString("\n") { it.messages })
        }

        track(git, branch)
    }

    private fun track(git: Git, branch: String) {
        git.repository.config.apply {
            setString(BRANCH, branch, REMOTE, ORIGIN)
            setString(BRANCH, branch, MERGE, "refs/heads/$branch")
            save()
        }
    }

    private fun credentialsOf(token: String?): CredentialsProvider? = token
        ?.takeIf {
            it.isNotBlank()
        }?.let { UsernamePasswordCredentialsProvider(TOKEN_USER, it) }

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
        const val NETWORK_SECONDS = 60
        const val MAIN = "main"
        const val CORE = "core"
        const val AUTO_CRLF = "autocrlf"
        const val COMMIT = "commit"
        const val GPG_SIGN = "gpgsign"
        const val FALSE = "false"
        const val ORIGIN = "origin"
        const val REMOTE = "remote"
        const val BRANCH = "branch"
        const val MERGE = "merge"
        const val URL = "url"
        const val FETCH = "fetch"
        const val HIDDEN_PREFIX = "."
        const val TOKEN_USER = "x-access-token"
        const val FIRST_MESSAGE = "Notekea: the vault before its first sync"
        const val RESOLVED_MESSAGE = "Notekea: settled the conflict of"
        const val DELETED_MESSAGE = "Notekea: deleted here"
        const val INTERRUPTED = "This vault was left in the middle of a sync: repair it before syncing again"
        val NOT_A_REPOSITORY = SyncError.Failed("This vault is not a Git repository yet")

        val EXCLUDED = listOf(
            "*.notekea-tmp",
            ".trash/",
            ".obsidian/workspace.json",
            ".obsidian/workspace-mobile.json",
            ".DS_Store",
            ".*.icloud",
            "._*.tmp"
        )
    }
}
