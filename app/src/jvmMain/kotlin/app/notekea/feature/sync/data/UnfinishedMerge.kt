package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState

/**
 * A merge or a rebase stopped half way: the notes may hold Git's conflict marks, which no device is to get. Notekea
 * undoes only those it knows whole. To touch nothing of the others loses nothing.
 */
internal class UnfinishedMerge(private val repository: Repository) {
    val isThere: Boolean
        get() = repository.repositoryState != RepositoryState.SAFE && repository.repositoryState != RepositoryState.BARE

    val rebaseFolder: File?
        get() = File(repository.directory, REBASE_FOLDER).takeIf { it.isDirectory }

    /** A rebase leaves the repository on no branch, and keeps the branch's name in a file. */
    val rebasedBranch: String?
        get() = rebaseFolder?.let { textOf(File(it, REBASED)) }

    /** Where Git put what was not committed when it began. */
    val stash: ObjectId?
        get() = (textOf(mergeStash) ?: rebaseFolder?.let { textOf(File(it, REBASE_STASH)) })?.let(ObjectId::fromString)

    private val mergeStash = File(repository.directory, MERGE_STASH)

    fun forgetStash() {
        mergeStash.delete()
    }

    /** With the [index] held, no other Git can stop one half way before it is let go. */
    fun refuse(index: DirCache? = null) {
        refuseUnknown(index ?: repository.readDirCache())
        if (isThere) throw UnfinishedMergeException()
    }

    fun refuseUnknown(index: DirCache = repository.readDirCache()) {
        val isKnown = if (isThere) isKnown(index) else !index.hasUnmergedPaths()
        if (!isKnown) throw LeftByGitException()
    }

    private fun isKnown(index: DirCache): Boolean {
        val isOnBranch = rebaseFolder == null || rebasedBranch?.startsWith(Constants.R_HEADS) == true
        val isStashThere = stash?.let(repository.objectDatabase::has) ?: true
        val isWhole = (0 until index.entryCount).map(index::getEntry).none { it.isAssumeValid || it.isSkipWorkTree }
        return repository.repositoryState in KNOWN && isOnBranch && isStashThere && isWhole
    }

    private fun textOf(file: File): String? = file.takeIf { it.isFile }?.readText()?.trim()

    private companion object {
        const val REBASE_FOLDER = "rebase-merge"
        const val REBASED = "head-name"
        const val REBASE_STASH = "autostash"
        const val MERGE_STASH = "MERGE_AUTOSTASH"

        val KNOWN = setOf(
            RepositoryState.MERGING,
            RepositoryState.MERGING_RESOLVED,
            RepositoryState.REBASING_MERGE,
            RepositoryState.REBASING_INTERACTIVE
        )
    }
}
