package app.notekea.feature.sync.data

import app.notekea.core.common.files.nameKeyOf
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.TreeWalk

/** Names differing only in case would overwrite each other on macOS and Windows, losing one on commit. */
internal object CaseTwins {
    private const val SAME_NAME = "On this computer these names are the same, give one of them another:"

    fun isCaseTold(git: Git): Boolean = !File(git.repository.directory, Constants.HEAD.lowercase()).exists()

    fun refuse(git: Git, theirs: ObjectId, ours: ObjectId?) {
        val here = filesOf(git, ours)
        val there = filesOf(git, theirs)
        val shared = filesOf(git, ours?.let { JGitPending.baseOf(git, it, theirs) })
        val merged = kept(here, there, shared) + kept(there, here, shared)

        val twins = merged.groupBy(::nameKeyOf).values.filter { it.size > 1 }
        check(twins.isEmpty()) { "$SAME_NAME ${twins.flatten().sorted().joinToString()}" }
    }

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
