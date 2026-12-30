package app.notekea.feature.sync.data

import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState

/** A merge or a rebase stopped half way: the notes may hold Git's conflict marks, which no device is to get. */
internal object UnfinishedMerge {
    fun isIn(repository: Repository): Boolean =
        repository.repositoryState != RepositoryState.SAFE && repository.repositoryState != RepositoryState.BARE

    /** With the [index] held, no other Git can stop one half way before it is let go. */
    fun refuse(repository: Repository, index: DirCache? = null) {
        if (isIn(repository) || index?.hasUnmergedPaths() == true) throw UnfinishedMergeException()
    }
}
