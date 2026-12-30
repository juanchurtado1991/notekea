package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.revwalk.filter.RevFilter
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import org.eclipse.jgit.treewalk.EmptyTreeIterator

internal object JGitPending {
    fun of(git: Git): Int = (waiting(git) + unpushed(git, git.repository.branch)).size

    // What iCloud took to its servers stays as it was sent.
    private fun waiting(git: Git): List<String> {
        val vault = git.repository.workTree
        val names = VaultNames(vault)

        val told = JGitExclude.leftOut(git) + PathNotice.UNREAD.waiting(git.repository.directory)

        return (uncommitted(git) - told).filterNot { path ->
            !File(vault, path).exists() && isInCloud(names, path)
        }
    }

    private fun isInCloud(names: VaultNames, path: String): Boolean = try {
        names.presenceOf(path) == NotePresence.IN_CLOUD
    } catch (_: FolderUnreadable) {
        // Counted; the next sync names the folder.
        false
    }

    fun namesOf(git: Git, branch: String = git.repository.branch): Set<String> =
        uncommitted(git) + unpushed(git, branch)

    fun uncommitted(git: Git): Set<String> {
        val status = VaultFiles.statusOf(git)

        return listOf(
            status.added,
            status.changed,
            status.modified,
            status.missing,
            status.removed,
            NeverShared(git).shareableOf(status)
        ).flatten().toSet()
    }

    private fun unpushed(git: Git, branch: String): Set<String> {
        val repository = git.repository

        // The branch's commit, not HEAD: mid-rebase HEAD lacks the commits not yet replayed.
        val head = repository.resolve("${Constants.R_HEADS}$branch")
            ?: repository.resolve(Constants.HEAD)
            ?: return emptySet()

        val remote = repository.resolve("${JGitBranches.REMOTE_REFS}$branch")

        val base = remote?.let { baseOf(git, head, it) }
        if (base == head) return emptySet()
        return between(git, head, base)
    }

    fun baseOf(git: Git, ours: ObjectId, theirs: ObjectId): ObjectId? = RevWalk(git.repository).use { walk ->
        walk.revFilter = RevFilter.MERGE_BASE
        walk.markStart(walk.parseCommit(ours))
        walk.markStart(walk.parseCommit(theirs))
        walk.next()?.toObjectId()
    }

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
