package app.notekea.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Ref

/**
 * The branch a vault syncs on when it is first connected: the remote's when it already has one, so a vault made in
 * Notekea (on `main`) joins a remote whose history is on `master`, or another single branch, instead of starting a
 * second one beside it.
 */
internal object JGitBranches {
    /** What the names of the remote's branches, as last fetched, start with. */
    const val REMOTE_REFS = "refs/remotes/origin/"

    private val PREFERRED = listOf("main", "master")

    /** Drops what was last fetched, each name itself and never the branch it may stand for (`origin/HEAD`). */
    fun forgetRemote(git: Git) {
        val repository = git.repository

        remoteRefs(git).forEach {
            val update = repository.updateRef(it.name, true)
            update.isForceUpdate = true
            update.delete()
        }
    }

    fun remoteRefs(git: Git): List<Ref> = git.repository.refDatabase.getRefsByPrefix(REMOTE_REFS)

    /** Puts back [refs], as [remoteRefs] gave them before [forgetRemote]. */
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

        if (repository.resolve(Constants.HEAD) == null) {
            // Nothing committed yet: the branch only has a name, which follows the remote's.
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
