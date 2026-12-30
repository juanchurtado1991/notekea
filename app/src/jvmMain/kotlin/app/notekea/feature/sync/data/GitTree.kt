package app.notekea.feature.sync.data

import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.TreeWalk

internal object GitTree {
    fun filesOf(repository: Repository, commit: ObjectId?): Map<String, GitFile> {
        if (commit == null) return emptyMap()

        return TreeWalk(repository).use { walk ->
            walk.addTree(treeOf(repository, commit))
            walk.isRecursive = true

            generateSequence { walk.takeIf { it.next() } }
                .associate { it.pathString to GitFile(it.getFileMode(0), it.getObjectId(0)) }
        }
    }

    fun treeOf(repository: Repository, commit: ObjectId): ObjectId = RevWalk(repository).use {
        it.parseCommit(commit).tree
    }
}
