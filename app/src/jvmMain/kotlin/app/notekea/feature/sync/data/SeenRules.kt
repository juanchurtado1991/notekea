package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId

/**
 * The lists of ignored files at Notekea's last commit, and those Git has committed or brought since. Whoever shortened
 * or deleted one, the person, their own Git or another program, what it kept out stays on this computer until the person
 * says otherwise.
 */
internal class SeenRules(private val git: Git) {
    private val repository = git.repository

    /** Before NeverShared is asked. */
    fun keepUncovered(status: Status) {
        if (status.untracked.isEmpty()) return
        val then = setOfNotNull(repository.resolve(SEEN), repository.resolve(Constants.HEAD)).mapNotNull(::rulesOf)
        if (then.isEmpty()) return

        val uncovered = NeverShared(git).shareableOf(status).filter { path -> then.any { it.isIgnored(path) } }
        JGitExclude.keepPrivate(git, uncovered)
        PathNotice.KEPT_HERE.add(repository.directory, uncovered)
    }

    private fun rulesOf(commit: ObjectId): IgnoreRules? {
        val lists = GitTree.filesOf(repository, commit).filterKeys(IgnoreRules::isGitignore)
        if (lists.isEmpty()) return null
        return IgnoreRules(repository) { path -> lists[path]?.let { repository.open(it.blob).openStream() } }
    }

    /** Only once a commit has compared with them. */
    fun follow() {
        val head = repository.resolve(Constants.HEAD) ?: return
        val seen = repository.exactRef(SEEN)?.objectId
        if (seen != head) GitRefs.point(repository, SEEN, head, REASON, seen)
    }

    private companion object {
        const val SEEN = "refs/notekea/seen"
        const val REASON = "Notekea: the lists of ignored files seen"
    }
}
