package app.notekea.feature.sync.data

import app.notekea.core.notes.data.AppRemovals
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.api.errors.EmptyCommitException
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState

internal object JGitCommit {
    private const val USER = "user"
    private const val NAME = "name"
    private const val EMAIL = "email"
    private const val AUTHOR = "Notekea"
    private const val AUTHOR_EMAIL = "notekea@localhost"

    /** [agreed] are the missing notes the person said to delete everywhere. */
    fun all(
        git: Git,
        removals: AppRemovals,
        message: String,
        agreed: Set<String> = emptySet()
    ) {
        JGitBranches.refuseDetached(git)
        reviewLeftOut(git)

        val made = removals.of(git.repository.workTree.path)
        val status = VaultFiles.statusOf(git)
        if (!status.isClean) commit(git, message, status, MissingNotes(git, made).goneOf(status, agreed))
        removals.forget(made)
    }

    private fun commit(
        git: Git,
        message: String,
        status: Status,
        gone: Set<String>
    ) {
        val changed = status.untracked + status.modified + status.conflicting
        val large = LargeFiles.leaveOut(git, changed + status.changed + status.added)
        val nested = NestedRepositories.leaveOut(git, status.untracked)

        stage(git, changed + gone - large.toSet() - nested.toSet())
        commit(git, message)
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

    private fun stage(git: Git, paths: Set<String>) {
        if (paths.isEmpty()) return
        val add = git.add()
        paths.forEach { add.addFilepattern(it) }
        add.call()
    }

    private fun commit(git: Git, message: String) {
        val author = authorOf(git.repository)
        val isMerging = git.repository.repositoryState != RepositoryState.SAFE

        try {
            git
                .commit()
                .setMessage(message)
                .setAuthor(author)
                .setCommitter(author)
                .setAllowEmpty(isMerging)
                .setNoVerify(true)
                .call()
        } catch (_: EmptyCommitException) {
            // Only what is left out had changed, or a nested repository: nothing to commit.
        }
    }
}
