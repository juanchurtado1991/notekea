package app.notekea.sync.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.ConflictCopies
import app.notekea.sync.domain.GitRepository
import app.notekea.sync.domain.RepairChoice
import app.notekea.sync.domain.SyncError
import app.notekea.sync.domain.UnfinishedSync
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
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.time.Clock

/**
 * [GitRepository] with JGit on the vault's folder: one remote, `origin`, one branch; what Notekea writes for itself
 * stays out through `.git/info/exclude`, which is never committed nor touches the vault's own `.gitignore`. Whatever
 * changes the vault's files holds [locks], never while the network is waited for.
 */
class JGitRepository(
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val locks: NoteLocks
) : GitRepository {
    override suspend fun connect(
        vaultPath: String,
        remoteUrl: String,
        token: String?,
        keep: suspend () -> Unit
    ): Outcome<Unit, SyncError> = git(vaultPath, isCreated = true) { git ->
        refuseUnfinished(git)

        val known = JGitBranches.remoteRefs(git)
        val start = JGitStart(git)
        start.begin(addressOf(git))
        pointTo(git, remoteUrl)
        var isConnected = false

        // One that could not be reached, or takes no push, leaves the vault as it was, with the remote it syncs with:
        // its notes brought in would be sent to that one.
        try {
            JGitCommit.all(git, FIRST_MESSAGE)
            fetch(git, token)

            locks.moving {
                JGitCommit.all(git, JGitMerge.SAVED_MESSAGE)
                start.bringing()
                JGitBranches.followRemote(git)
                bringIn(git)
                start.brought()
            }

            pushIn(git, token)

            // Git's calls do not stop when cancelled: it is taken back here, or kept to the end.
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
        // Any other repository is the person's own, perhaps never synced here: nothing is written in it.
        val isTried = opened(vaultPath) { JGitStart(it).isOpen }.valueOrNull() ?: false
        if (isTried) git(vaultPath, remoteUrl) {}
    }

    // One that fails stays open, so nothing syncs until all of it is back.
    private suspend fun goBack(git: Git, known: List<Ref>) {
        val start = JGitStart(git)
        val address = start.address

        locks.moving { LargeFiles.keptAside(git) { start.goBack() } }

        if (address != null && address != addressOf(git)) {
            pointTo(git, address)
            JGitBranches.rememberRemote(git, known)
        }

        start.end()
    }

    // The app closed, or going back failed, while another remote was tried: taken back, or ended when it is the one
    // [kept]. A merge cut short is the person's to repair first.
    private suspend fun settleAttempt(git: Git, kept: String?) {
        val start = JGitStart(git)
        val isLeft = start.isOpen && (start.isGoingBack || !JGitRepair(git).isUnfinished)
        if (!isLeft) return

        val isKept = kept != null && kept == addressOf(git)
        if (isKept && !start.isGoingBack) start.end() else goBack(git, emptyList())
    }

    private fun addressOf(git: Git): String? = git.repository.config.getString(REMOTE, ORIGIN, URL)

    // What was fetched is known of the remote it came from: another one starts with nothing known.
    private fun pointTo(git: Git, url: String) {
        if (addressOf(git) != url) JGitBranches.forgetRemote(git)
        val config = git.repository.config

        config.setString(REMOTE, ORIGIN, URL, url)
        config.setString(REMOTE, ORIGIN, FETCH, "+refs/heads/*:${JGitBranches.REMOTE_REFS}*")
        config.save()
    }

    override suspend fun commitAll(
        vaultPath: String,
        message: String
    ): Outcome<Unit, SyncError> = git(vaultPath) {
        JGitCommit.all(it, message)
    }

    override suspend fun pull(
        vaultPath: String,
        token: String?
    ): Outcome<Unit, SyncError> = git(vaultPath) {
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
        LeftOutNotice.told(
            File(vaultPath, Constants.DOT_GIT),
            files.map { it.value }
        )
    }

    override suspend fun pendingChanges(vaultPath: String): Int =
        git(vaultPath) { JGitPending.of(it) }.valueOrNull() ?: 0

    override suspend fun unfinished(vaultPath: String): UnfinishedSync? = (
        git(vaultPath) { JGitRepair(it).unfinished() }
    ).valueOrNull()

    override suspend fun repair(
        vaultPath: String,
        choice: RepairChoice
    ): Outcome<Unit, SyncError> = git(vaultPath) {
        locks.moving { JGitRepair(git = it).repair(choice) }
    }

    override suspend fun conflicts(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        val root = File(vaultPath)
        if (!root.isDirectory) return@withContext emptyList()

        // Never into a hidden folder: .git's objects outnumber the notes and this runs after
        // every sync, and a note beside its copy in .trash would be a conflict nothing settles.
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
        locks.moving { settle(vaultPath, note, choice) }
        JGitCommit.all(git, "$RESOLVED_MESSAGE ${note.nameWithoutExtension}")
    }

    private fun settle(vaultPath: String, note: RelativePath, choice: ConflictChoice) {
        val copy = File(vaultPath, ConflictCopies.copyOf(note).value).toPath()
        val original = File(vaultPath, note.value).toPath()

        when (choice) {
            ConflictChoice.MINE -> {
                Files.move(copy, original, StandardCopyOption.REPLACE_EXISTING)
            }

            ConflictChoice.THEIRS -> {
                // One too large to sync is in no commit: this is its only copy.
                val isOnly = LargeFiles.isOver(copy.toFile())
                if (isOnly) VaultAside(File(vaultPath)).discard(copy.toFile()) else Files.delete(copy)
            }

            ConflictChoice.BOTH -> {
                // "Note (mine).md" may be there from an earlier conflict: a free name, never a failure.
                val wanted = File(vaultPath, ConflictCopies.mineOf(note).value)

                FreeFile.moveBeside(
                    copy.toFile(),
                    wanted
                )
            }
        }
    }

    private suspend fun <T> git(
        vaultPath: String,
        kept: String? = null,
        isCreated: Boolean = false,
        block: suspend (Git) -> T
    ): Outcome<T, SyncError> = opened(vaultPath, isCreated) {
        StaleIndexLock.clear(
            File(vaultPath),
            clock.now()
        )

        JGitExclude.ensure(it, EXCLUDED)
        keepSyncable(it)
        LargeFiles.putBack(it, before = null)
        settleAttempt(it, kept)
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

    // In the middle of a merge or a rebase the notes may hold Git's conflict marks, which a commit would send to
    // every device: the person repairs the vault first (Settings → Sync's repair, `JGitRepair`).
    private fun refuseUnfinished(git: Git) {
        check(!JGitRepair(git).isUnfinished) { INTERRUPTED }
    }

    private fun fetch(git: Git, token: String?) {
        git
            .fetch()
            .setRemote(ORIGIN)
            // A branch the remote no longer has is not taken for one that holds our commits.
            .setRemoveDeletedRefs(true)
            // A network that stopped answering ends the sync with an error, never a ring that turns for good.
            .setTimeout(NETWORK_SECONDS)
            .setCredentialsProvider(credentialsOf(token))
            .call()
    }

    private fun bringIn(git: Git) {
        val theirs = git.repository.resolve(JGitBranches.REMOTE_REFS + git.repository.branch) ?: return

        JGitMerge(git) { JGitCommit.all(git, it) }.bring(theirs)
    }

    private fun pushIn(git: Git, token: String?) {
        val head = git.repository.resolve(JGitMerge.HEAD) ?: return
        val branch = git.repository.branch

        // With nothing the remote lacks there is nothing to push, and the remote is not asked to be written: a
        // repository the person can only read (someone else's notes, a read-only token) still connects and syncs
        // what it publishes.
        val isUpToDate = head == git.repository.resolve(JGitBranches.REMOTE_REFS + branch)

        if (isUpToDate) {
            return track(git, branch)
        }

        val updates = git
            .push()
            .setRemote(ORIGIN)
            .setTimeout(NETWORK_SECONDS)
            .setRefSpecs(RefSpec("refs/heads/$branch:refs/heads/$branch"))
            .setCredentialsProvider(credentialsOf(token))
            .call()
            .flatMap { it.remoteUpdates }

        val refused = updates.firstOrNull {
            it.status != RemoteRefUpdate.Status.OK && it.status != RemoteRefUpdate.Status.UP_TO_DATE
        }

        if (refused != null) error("$PUSH_REFUSED ${refused.status}: ${refused.message.orEmpty()}")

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

    // Written in the vault's own repository, where the person's own Git reads it too. Notes stay byte for byte as
    // written, whatever line ends the computer's settings want. And nothing here can sign: with a repository that asks
    // for it every commit, a merge's or a rebase's too, would fail.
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
        // As long as a slow connection may stay silent in the middle of a fetch or a push.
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
        const val PUSH_REFUSED = "The remote refused the push"
        const val INTERRUPTED = "This vault was left in the middle of a sync: repair it before syncing again"
        val NOT_A_REPOSITORY = SyncError.Failed("This vault is not a Git repository yet")

        // Notekea's own files: a half-written save, its trash, Obsidian's window layout, macOS's folder files.
        val EXCLUDED = listOf(
            "*.notekea-tmp",
            ".trash/",
            ".obsidian/workspace.json",
            ".obsidian/workspace-mobile.json",
            ".DS_Store"
        )
    }
}
