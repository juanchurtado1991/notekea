package app.notekea.feature.sync.data

import app.notekea.core.notes.data.AppRemovals
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.lib.CommitBuilder
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.lib.Repository

internal object JGitCommit {
    private const val USER = "user"
    private const val NAME = "name"
    private const val EMAIL = "email"
    private const val AUTHOR = "Notekea"
    private const val AUTHOR_EMAIL = "notekea@localhost"
    private const val REASON = "commit:"
    const val INDEX_NOT_WRITTEN = "The vault's Git index could not be written"

    /** [agreed] are the missing notes the person said to delete everywhere. */
    fun all(
        git: Git,
        removals: AppRemovals,
        message: String,
        agreed: Set<String> = emptySet()
    ) {
        JGitBranches.refuseDetached(git)
        val repository = git.repository
        val made = removals.of(repository.workTree.path)

        val compared = HeldIndex.of(repository) { index ->
            UnfinishedMerge(repository).refuse(index)
            reviewLeftOut(git)
            val status = VaultFiles.statusOf(git)
            SeenRules(git).keepUncovered(status)
            val gone = MissingNotes(git, made).goneOf(status, agreed, VaultMove(git).isBringingBack)
            val unread = if (status.isClean) emptySet() else commit(git, index, message, status, gone)
            PathNotice.UNREAD.replace(repository.directory, unread)
            repository.resolve(Constants.HEAD)
        }

        if (compared != null) SeenRules.follow(git, compared)
        removals.forget(made)
    }

    private fun commit(
        git: Git,
        index: DirCache,
        message: String,
        status: Status,
        gone: Set<String>
    ): Set<String> {
        val never = NeverShared(git)
        val new = never.shareableOf(status)
        val large = LargeFiles.leaveOut(git, new + status.modified + status.changed + status.added)
        val nested = NestedRepositories.leaveOut(git, new)
        val stuck = MoveRoom(git).stuck
        val left = (large + nested + status.added.filter(never::has) + stuck).toSet()

        val unread = Staging(git, index).stage(new + status.modified - gone - left, gone, left)
        write(git.repository, index, message)
        return unread + stuck
    }

    private fun write(repository: Repository, index: DirCache, message: String) {
        val head = repository.resolve(Constants.HEAD)

        repository.newObjectInserter().use { inserter ->
            val tree = index.writeTree(inserter)
            index.write()
            check(index.commit()) { INDEX_NOT_WRITTEN }

            // Only what is left out had changed.
            val isChanged = if (head == null) index.entryCount > 0 else tree != GitTree.treeOf(repository, head)
            if (!isChanged) return

            val author = authorOf(repository)

            val commit = CommitBuilder().apply {
                setTreeId(tree)
                head?.let(::setParentId)
                setAuthor(author)
                setCommitter(author)
                this.message = message
            }

            val written = inserter.insert(commit)
            inserter.flush()
            GitRefs.point(repository, Constants.HEAD, written, "$REASON $message", head)
        }
    }

    fun authorOf(repository: Repository): PersonIdent {
        val config = repository.config

        return PersonIdent(
            config.getString(USER, null, NAME) ?: AUTHOR,
            config.getString(USER, null, EMAIL) ?: AUTHOR_EMAIL
        )
    }

    // One that no longer fits is not synced, and neither is its going: the others keep the version that did. One they
    // never had goes like any other, or its old name would stay taken for good.
    private fun reviewLeftOut(git: Git) {
        val shared by lazy { JGitBranches.sharedFiles(git) }

        JGitExclude.review(git) { path ->
            val file = File(git.repository.workTree, path)
            val isGone = !file.exists() && path in shared
            isGone || LargeFiles.isOver(file) || NestedRepositories.isNested(file)
        }
    }
}
