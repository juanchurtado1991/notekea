package app.notekea.sync.data

import app.notekea.core.notes.domain.nameKeyOf
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.File

/**
 * Two files whose names differ only in case ("Ideas.md", "ideas.md"), which a repository holds and the disk of macOS
 * and Windows does not: the second would be written over the first, and the next commit would lose one of them.
 */
internal object CaseTwins {
    private const val SAME_NAME = "On this computer these names are the same, give one of them another:"

    /** Asked of the disk itself: every repository has its `HEAD`. */
    fun isCaseTold(git: Git): Boolean = !File(git.repository.directory, Constants.HEAD.lowercase()).exists()

    /** Stops when what [ours] and [theirs] come to once merged has two such files. */
    fun refuse(git: Git, theirs: ObjectId, ours: ObjectId?) {
        val here = filesOf(git, ours)
        val there = filesOf(git, theirs)
        val shared = filesOf(git, ours?.let { JGitPending.baseOf(git, it, theirs) })
        val merged = kept(here, there, shared) + kept(there, here, shared)

        val twins = merged.groupBy(::nameKeyOf).values.filter { it.size > 1 }
        check(twins.isEmpty()) { "$SAME_NAME ${twins.flatten().sorted().joinToString()}" }
    }

    /** The paths of [side] a merge leaves: those the [other] has too, and those made or changed since [shared]. */
    private fun kept(
        side: Map<String, ObjectId>,
        other: Map<String, ObjectId>,
        shared: Map<String, ObjectId>
    ): Set<String> = side.filter { (path, content) -> path in other || content != shared[path] }.keys

    private fun filesOf(git: Git, commit: ObjectId?): Map<String, ObjectId> {
        if (commit == null) return emptyMap()

        return TreeWalk(git.repository).use { walk ->
            walk.addTree(RevWalk(git.repository).use { it.parseCommit(commit).tree })
            walk.isRecursive = true
            generateSequence { walk.takeIf { it.next() } }.associate { it.pathString to it.getObjectId(0) }
        }
    }
}
