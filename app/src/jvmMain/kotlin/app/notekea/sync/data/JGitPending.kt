package app.notekea.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.revwalk.filter.RevFilter
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import org.eclipse.jgit.treewalk.EmptyTreeIterator

/** The files changed here and not on the remote: uncommitted ones, and those of the commits not pushed yet. */
internal object JGitPending {
    fun of(git: Git): Int = namesOf(git).size

    /** Their paths in the vault; [branch] is the one whose commits count, which a rebase cut short leaves. */
    fun namesOf(git: Git, branch: String = git.repository.branch): Set<String> =
        uncommitted(git) + unpushed(git, branch)

    fun uncommitted(git: Git): Set<String> {
        val status = git.status().call()

        return listOf(
            status.added,
            status.changed,
            status.modified,
            status.missing,
            status.removed,
            status.untracked
        ).flatten().toSet()
    }

    private fun unpushed(git: Git, branch: String): Set<String> {
        val repository = git.repository

        // The branch's own commit, not HEAD: in the middle of a rebase HEAD is the remote's commit plus those
        // replayed so far, and the branch still holds every commit made here.
        val head = repository.resolve("${Constants.R_HEADS}$branch")
            ?: repository.resolve(Constants.HEAD)
            ?: return emptySet()

        val remote = repository.resolve("${JGitBranches.REMOTE_REFS}$branch")

        val base = remote?.let { baseOf(git, head, it) }
        if (base == head) return emptySet()
        return between(git, head, base)
    }

    /** The last commit [ours] and [theirs] share; null when they share none. */
    fun baseOf(git: Git, ours: ObjectId, theirs: ObjectId): ObjectId? = RevWalk(git.repository).use { walk ->
        walk.revFilter = RevFilter.MERGE_BASE
        walk.markStart(walk.parseCommit(ours))
        walk.markStart(walk.parseCommit(theirs))
        walk.next()?.toObjectId()
    }

    /** The files the commit [to] changed since [from], or since nothing. */
    fun between(git: Git, to: ObjectId, from: ObjectId?): Set<String> {
        val repository = git.repository

        return repository.newObjectReader().use { reader ->
            val old = from?.let {
                CanonicalTreeParser().apply {
                    reset(reader, RevWalk(repository).use { walk -> walk.parseCommit(it).tree })
                }
            } ?: EmptyTreeIterator()

            val new = CanonicalTreeParser().apply {
                reset(reader, RevWalk(repository).use { walk -> walk.parseCommit(to).tree })
            }

            git
                .diff()
                .setOldTree(old)
                .setNewTree(new)
                .call()
                .map {
                    it.newPath.takeUnless { path -> path == "/dev/null" } ?: it.oldPath
                }.toSet()
        }
    }
}
