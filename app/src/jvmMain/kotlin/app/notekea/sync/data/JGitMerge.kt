package app.notekea.sync.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictCopies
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
import java.io.File
import java.nio.file.Files

/**
 * Brings the remote's commit [theirs] into the vault: a rebase of ours on it when nothing clashes, so the history
 * stays a line; when a note changed on both sides, a merge that keeps the remote's version in the note and ours in
 * its conflict copy, both committed, so a pull never stops half done.
 */
internal class JGitMerge(
    private val git: Git,
    private val isCaseTold: Boolean = CaseTwins.isCaseTold(git),
    private val commit: (message: String) -> Unit
) {
    private val repository: Repository = git.repository

    fun bring(theirs: ObjectId) {
        // What was saved while the remote answered: going back to the last commit would take it away.
        commit(SAVED_MESSAGE)

        val saved = repository.resolve(HEAD)
        val base = saved?.let { JGitPending.baseOf(git, it, theirs) }

        if (!isCaseTold) CaseTwins.refuse(git, theirs, saved, base)
        keepLargeFiles(theirs, base)

        val before = repository.resolve(HEAD) ?: return fastForward(theirs)

        // A rebase writes again every version of our commits, a merge only what the remote changed.
        val isRewritten = LargeFiles.leftOut(git).let { large ->
            large.isNotEmpty() && JGitPending.between(git, before, base).any { it in large }
        }

        if (isRewritten || !isRebased(theirs)) merge(before, theirs)
    }

    // A file too large to sync is one Git does not see changed, and what the remote did to it would be done to it here.
    private fun keepLargeFiles(theirs: ObjectId, base: ObjectId?) {
        val large = LargeFiles.leftOut(git)
        if (large.isEmpty()) return

        JGitPending.between(git, theirs, base).filter { it in large }.forEach { path ->
            if (blobOf(theirs, path) == null) {
                git
                    .rm()
                    .setCached(true)
                    .addFilepattern(path)
                    .call()

                commit(SAVED_MESSAGE)
            } else {
                Files.move(File(repository.workTree, path).toPath(), freeCopyOf(path).toPath())
                git.checkout().addPath(path).call()
            }
        }
    }

    // Whether ours went on [theirs]; if not, stopped by a clash or by a failure, the vault is as it was.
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

    // A vault with nothing committed yet (an empty folder): its branch starts at the remote's commit.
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

    // A step that fails here would leave the vault half merged, its notes full of conflict marks, and the next sync
    // would commit them: everything goes back to what was committed before the merge instead.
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
            // A merge that did not happen (a note changed meanwhile, a file Git could not write) is no pull: said
            // with the files it stopped at, rather than the push being refused next with no cause shown.
            check(result.mergeStatus.isSuccessful) { notMerged(result) }
            return
        }

        refuseFileAgainstFolder(clashing)

        keepBothSides(clashing, before, theirs)
    }

    private fun keepBothSides(clashing: Set<String>, before: ObjectId, theirs: ObjectId) {
        val clashes = clashing.map { Clash(it, blobOf(before, it), blobOf(theirs, it)) }

        // Every note first and the copies after: a copy's own name may be a clashing note too ("Plan (conflict).md"),
        // whose version is then set aside as any file there, and never written over a copy just made.
        clashes.forEach(::writeNote)
        clashes.forEach(::writeCopy)

        // Staged by the commit: staged here, notes left as they were would show nothing to commit and end no merge.
        commit("$MERGE_MESSAGE, both versions kept of ${clashing.size}")
    }

    /** The remote's version in the note; ours when the remote deleted it. */
    private fun writeNote(clash: Clash) {
        val file = File(repository.workTree, clash.path)
        (clash.theirs ?: clash.ours)?.let { write(it, file) } ?: file.delete()
    }

    /** Our version beside the note, when the note has the remote's. */
    private fun writeCopy(clash: Clash) {
        if (clash.theirs == null || clash.ours == null) return
        write(clash.ours, freeCopyOf(clash.path))
    }

    private fun freeCopyOf(path: String): File {
        val note = RelativePath(path)
        val copy = File(repository.workTree, ConflictCopies.copyOf(note).value)

        // An older conflict of this note not settled yet, or a note of that name: the person's too, set aside.
        if (copy.exists()) {
            val mine = File(repository.workTree, ConflictCopies.mineOf(note).value)
            FreeFile.moveBeside(copy, mine)
        }

        return copy
    }

    // Straight to the file: a video is never whole in memory, which JGit refuses past 50 MB.
    private fun write(blob: ObjectId, file: File) {
        file.outputStream().use { repository.open(blob).copyTo(it) }
    }

    /** A note changed on both sides, with each one's version in the repository; null where it was deleted. */
    private class Clash(
        val path: String,
        val ours: ObjectId?,
        val theirs: ObjectId?
    )

    // A note on one side where the other has a folder of that name (or a link) is left unmerged with no content
    // conflict, and a commit would keep one side only: the vault goes back to its last commit and the person renames
    // one of them.
    private fun refuseFileAgainstFolder(clashing: Set<String>) {
        val unmerged = git.status().call().conflicting - clashing
        check(unmerged.isEmpty()) { "$FILE_AND_FOLDER ${unmerged.sorted().joinToString()}" }
    }

    private fun notMerged(result: MergeResult): String {
        val paths = result.failingPaths?.keys.orEmpty() + result.checkoutConflicts.orEmpty()
        return "$NOT_MERGED (${result.mergeStatus}): ${paths.sorted().joinToString()}"
    }

    private fun blobOf(
        commit: ObjectId,
        path: String
    ): ObjectId? = RevWalk(repository).use { walk ->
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
