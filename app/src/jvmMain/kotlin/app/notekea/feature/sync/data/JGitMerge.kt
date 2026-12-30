package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictCopies
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.MergeResult
import org.eclipse.jgit.api.RebaseCommand
import org.eclipse.jgit.api.RebaseResult
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.TreeWalk

/**
 * On a clash, merges keeping the remote's version in the note and ours in a conflict copy, so a pull never stops half
 * done.
 */
internal class JGitMerge(
    private val git: Git,
    private val isCaseTold: Boolean = CaseTwins.isCaseTold(git),
    private val commit: (message: String) -> Unit
) {
    private val repository: Repository = git.repository

    fun bring(theirs: ObjectId) {
        // Commit what was saved while the remote answered, or going back would drop it.
        commit(SAVED_MESSAGE)

        val before = repository.resolve(HEAD)
        if (!isCaseTold) CaseTwins.refuse(git, theirs, before)
        if (before == null) return fastForward(theirs)

        if (!isRebased(theirs)) merge(before, theirs)
    }

    private fun isRebased(theirs: ObjectId): Boolean = try {
        git
            .rebase()
            .setUpstream(theirs)
            .call()
            .status
            .isSuccessful
    } finally {
        if (repository.repositoryState.isRebasing) {
            git.rebase().setOperation(RebaseCommand.Operation.ABORT).call()
        }
    }

    private fun fastForward(theirs: ObjectId) {
        repository.updateRef(repository.fullBranch).apply {
            setNewObjectId(theirs)
            forceUpdate()
        }

        git
            .reset()
            .setRef(HEAD)
            .setMode(ResetCommand.ResetType.HARD)
            .call()
    }

    // A failed step would leave conflict marks the next sync would commit, so everything goes back.
    private fun merge(before: ObjectId, theirs: ObjectId) {
        try {
            mergeNow(before, theirs)
        } catch (exception: Exception) {
            // A merge that never started changed nothing, and a note may have been written meanwhile.
            if (repository.repositoryState != RepositoryState.SAFE) {
                git
                    .reset()
                    .setMode(ResetCommand.ResetType.HARD)
                    .setRef(before.name)
                    .call()
            }

            throw exception
        }
    }

    private fun mergeNow(before: ObjectId, theirs: ObjectId) {
        val result = git
            .merge()
            .include(theirs)
            .setCommit(true)
            .setMessage(MERGE_MESSAGE)
            .call()

        val clashing = result.conflicts?.keys.orEmpty()

        val isConflicting = result.mergeStatus == MergeResult.MergeStatus.CONFLICTING

        if (!isConflicting) {
            // Fail with the stopped files, or the push would be refused next with no cause shown.
            check(result.mergeStatus.isSuccessful) { notMerged(result) }
            return
        }

        refuseFileAgainstFolder(clashing)

        keepBothSides(clashing, before, theirs)
    }

    private fun keepBothSides(clashing: Set<String>, before: ObjectId, theirs: ObjectId) {
        val clashes = clashing.map { Clash(it, blobOf(before, it), blobOf(theirs, it)) }

        // All notes first, copies after: a copy's name may be a clashing note too, and must not overwrite it.
        clashes.forEach(::writeNote)
        clashes.forEach(::writeCopy)

        // Staged by the commit: staged here, unchanged notes would leave nothing to commit and end no merge.
        commit("$MERGE_MESSAGE, both versions kept of ${clashing.size}")
    }

    private fun writeNote(clash: Clash) {
        val file = File(repository.workTree, clash.path)
        (clash.theirs ?: clash.ours)?.let { write(it, file) } ?: file.delete()
    }

    private fun writeCopy(clash: Clash) {
        if (clash.theirs == null || clash.ours == null) return
        val note = RelativePath(clash.path)
        val copy = File(repository.workTree, ConflictCopies.copyOf(note).value)

        if (copy.exists()) {
            val mine = File(repository.workTree, ConflictCopies.mineOf(note).value)
            FreeFile.moveBeside(copy, mine)
        }

        write(clash.ours, copy)
    }

    // Streamed to the file: JGit refuses to hold past 50 MB in memory.
    private fun write(blob: ObjectId, file: File) {
        file.outputStream().use { repository.open(blob).copyTo(it) }
    }

    private class Clash(
        val path: String,
        val ours: ObjectId?,
        val theirs: ObjectId?
    )

    // A file against a folder has no content conflict, and a commit would keep one side only.
    private fun refuseFileAgainstFolder(clashing: Set<String>) {
        val unmerged = git.status().call().conflicting - clashing
        check(unmerged.isEmpty()) { "$FILE_AND_FOLDER ${unmerged.sorted().joinToString()}" }
    }

    private fun notMerged(result: MergeResult): String {
        val paths = result.failingPaths?.keys.orEmpty() + result.checkoutConflicts.orEmpty()
        return "$NOT_MERGED (${result.mergeStatus}): ${paths.sorted().joinToString()}"
    }

    private fun blobOf(commit: ObjectId, path: String): ObjectId? = RevWalk(repository).use { walk ->
        val tree = walk.parseCommit(commit).tree

        TreeWalk
            .forPath(repository, path, tree)
            ?.use { it.getObjectId(0) }
    }

    private val RebaseResult.Status.isSuccessful: Boolean
        get() =
            this == RebaseResult.Status.OK ||
                this == RebaseResult.Status.UP_TO_DATE ||
                this == RebaseResult.Status.FAST_FORWARD

    companion object {
        const val HEAD = "HEAD"
        const val MERGE_MESSAGE = "Notekea: sync"
        const val SAVED_MESSAGE = "Notekea: saved during the sync"
        const val NOT_MERGED = "The remote's changes could not be brought in"
        const val FILE_AND_FOLDER =
            "A note and a folder (or another kind of file) share a name here and on the remote, rename one:"
    }
}
