package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemoval
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.ObjectInserter

/**
 * What the last commit holds and the vault's folder does not. One is a deletion; several that the app neither moved nor
 * deleted ([removals]), and that are nowhere else in the vault, may be a disk or a folder that failed, so the person is
 * asked.
 */
internal class MissingNotes(private val git: Git, private val removals: List<AppRemoval>) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val names = VaultNames(vault)

    fun goneOf(status: Status, agreed: Set<String>): Set<String> {
        val gone = missingOf(status)
        if (gone.size <= ONE) return gone

        val lost = unexplained(gone - agreed, status.untracked)
        if (lost.size > ONE) throw NotesGone(lost.sorted())
        return gone
    }

    fun lostOf(status: Status): Set<String> = unexplained(missingOf(status), status.untracked)

    // In a folder that lists its names and opens none, Git calls its files modified.
    private fun missingOf(status: Status): Set<String> =
        (status.missing + status.removed + status.modified - JGitExclude.leftOut(git))
            .filterTo(mutableSetOf()) { names.presenceOf(it) == NotePresence.GONE }

    private fun unexplained(gone: Set<String>, new: Set<String>): Set<String> {
        // What is there again was put back since: losing it later is not the app's doing.
        val made = removals.map { it.path }.filter { names.presenceOf(it.value) == NotePresence.GONE }
        return notMoved(gone.filterNot { note -> made.any { RelativePath(note).isWithin(it) } }, new)
    }

    private fun notMoved(notes: List<String>, new: Set<String>): Set<String> {
        if (notes.isEmpty()) return emptySet()
        val committed = GitTree.filesOf(repository, repository.resolve(Constants.HEAD))
        val blobs = notes.associateWith { committed[it]?.blob }

        val sizes = repository.newObjectReader().use { reader ->
            blobs.values.filterNotNull().mapTo(mutableSetOf()) { reader.getObjectSize(it, Constants.OBJ_BLOB) }
        }

        val arrived = new
            .map { File(vault, it) }
            .filter { it.isFile && it.length() in sizes }
            .mapTo(mutableListOf(), ::blobOf)

        return notes.filterNotTo(mutableSetOf()) { arrived.remove(blobs[it]) }
    }

    private fun blobOf(file: File): ObjectId? = file.inputStream().use {
        ObjectInserter.Formatter().idFor(Constants.OBJ_BLOB, file.length(), it)
    }

    private companion object {
        const val ONE = 1
    }
}
