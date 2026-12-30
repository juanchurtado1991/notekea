package app.notekea.feature.sync.data

import org.eclipse.jgit.dircache.DirCacheEntry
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

    /** What the index holds and is not a clash. */
    fun stagedFilesOf(repository: Repository): Map<String, GitFile> {
        val index = repository.readDirCache()

        return (0 until index.entryCount)
            .map(index::getEntry)
            .filter { it.stage == DirCacheEntry.STAGE_0 }
            .associate { it.pathString to GitFile(it.fileMode, it.objectId) }
    }

    fun treeOf(repository: Repository, commit: ObjectId): ObjectId = RevWalk(repository).use {
        it.parseCommit(commit).tree
    }
}
