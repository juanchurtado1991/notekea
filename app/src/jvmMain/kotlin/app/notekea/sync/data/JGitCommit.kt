package app.notekea.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.errors.EmptyCommitException
import org.eclipse.jgit.lib.RepositoryState
import java.io.File

/**
 * Commits every change of the vault, leaving out first what no other device could use: files over the host's limit
 * ([LargeFiles]) and folders holding a repository of their own ([NestedRepositories]).
 */
internal object JGitCommit {
    private const val ALL = "."
    private const val USER = "user"
    private const val NAME = "name"
    private const val EMAIL = "email"
    private const val AUTHOR = "Notekea"
    private const val AUTHOR_EMAIL = "notekea@localhost"

    fun all(git: Git, message: String) {
        // What nothing keeps out any more (a film compressed, a folder no longer a repository) is synced again.
        val large = LargeFiles.hold(git)

        JGitExclude.review(git) {
            it in large || LargeFiles.isAside(git, it) || NestedRepositories.isNested(File(git.repository.workTree, it))
        }

        val status = git.status().call()
        val index = git.repository.readDirCache()
        val left = LargeFiles.leaveOut(git, status.untracked + large.filter { index.getEntry(it) != null })
        if (status.isClean) return

        NestedRepositories.leaveOut(git, status.untracked)

        git.add().addFilepattern(ALL).call()

        git
            .add()
            .setUpdate(true)
            .addFilepattern(ALL)
            .call()

        LargeFiles.bringBackRenamed(git, left.filter { it in status.untracked }, status.missing)
        LargeFiles.hold(git)

        commit(git, message)
    }

    private fun commit(git: Git, message: String) {
        val config = git.repository.config
        val name = config.getString(USER, null, NAME) ?: AUTHOR
        val email = config.getString(USER, null, EMAIL) ?: AUTHOR_EMAIL

        // A merge's commit is made whatever it holds.
        val isMerging = git.repository.repositoryState != RepositoryState.SAFE

        try {
            git
                .commit()
                .setMessage(message)
                .setAuthor(name, email)
                .setCommitter(name, email)
                .setAllowEmpty(isMerging)
                .setNoVerify(true)
                .call()
        } catch (_: EmptyCommitException) {
            // Only what was just left out had changed, or a nested repository: nothing to commit.
        }
    }
}
