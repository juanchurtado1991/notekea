package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Ref
import org.eclipse.jgit.lib.RepositoryState

/** A first connect takes the remote's branch, so a vault on `main` does not start a second history beside `master`. */
internal object JGitBranches {
    const val REMOTE_REFS = "refs/remotes/origin/"

    private val PREFERRED = listOf("main", "master")

    /** Deletes each ref itself, never the branch it may stand for (`origin/HEAD`). */
    fun forgetRemote(git: Git) {
        val repository = git.repository

        remoteRefs(git).forEach {
            val update = repository.updateRef(it.name, true)
            update.isForceUpdate = true
            update.delete()
        }
    }

    /** On no branch, a commit belongs to none and no device would get it. */
    fun refuseDetached(git: Git) {
        val repository = git.repository
        val isOnBranch = repository.fullBranch.startsWith(Constants.R_HEADS)
        if (!isOnBranch && repository.repositoryState == RepositoryState.SAFE) throw NoBranchException()
    }

    fun remoteRefs(git: Git): List<Ref> = git.repository.refDatabase.getRefsByPrefix(REMOTE_REFS)

    /** What the other devices get, as far as this one knows. */
    fun sharedFiles(git: Git): Set<String> {
        val repository = git.repository
        return GitTree.filesOf(repository, repository.resolve(REMOTE_REFS + repository.branch)).keys
    }

    fun rememberRemote(git: Git, refs: List<Ref>) {
        refs.forEach {
            val update = git.repository.updateRef(it.name, true)

            if (it.isSymbolic) {
                update.link(it.target.name)
            } else {
                update.setNewObjectId(it.objectId)
                update.forceUpdate()
            }
        }
    }

    fun followRemote(git: Git) {
        val repository = git.repository
        val local = repository.branch

        val remote = repository
            .refDatabase
            .getRefsByPrefix(REMOTE_REFS)
            .map { it.name.removePrefix(REMOTE_REFS) }
            .filter { it != Constants.HEAD }

        if (remote.isEmpty() || local in remote) return

        val chosen = PREFERRED.firstOrNull {
            it in remote
        } ?: remote.singleOrNull() ?: return

        // It may hold the person's own commits, so neither one takes the place of the other.
        if (repository.exactRef(Constants.R_HEADS + chosen) != null) throw BranchTakenException(local, chosen)

        if (repository.resolve(Constants.HEAD) == null) {
            repository.updateRef(Constants.HEAD).link("${Constants.R_HEADS}$chosen")
            return
        }

        git
            .branchRename()
            .setOldName(local)
            .setNewName(chosen)
            .call()
    }
}
