package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemoval
import java.io.File
import java.io.IOException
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
    private val stuck = MoveRoom(git).stuck

    /** With some already brought back, the last one missing is no deletion either. */
    fun goneOf(status: Status, agreed: Set<String>, isBringingBack: Boolean = false): Set<String> {
        val gone = missingOf(status)
        val unasked = if (isBringingBack) 0 else ONE
        if (gone.size <= unasked) return gone

        val lost = unexplained(gone - agreed, status.untracked)
        if (lost.size > unasked) throw NotesGone(lost.sorted())
        return gone
    }

    fun lostOf(status: Status): Set<String> = unexplained(missingOf(status), status.untracked)

    // In a folder that lists its names and opens none, Git calls its files modified.
    private fun missingOf(status: Status): Set<String> =
        (status.missing + status.removed + status.modified - JGitExclude.leftOut(git) - stuck)
            .filterTo(mutableSetOf()) { names.presenceOf(it) == NotePresence.GONE }

    private fun unexplained(gone: Set<String>, new: Set<String>): Set<String> {
        // What is there again was put back since: losing it later is not the app's doing.
        val made = removals.map { it.path }.filter { names.presenceOf(it.value) == NotePresence.GONE }
        return notMoved(gone.filterNot { note -> made.any { RelativePath(note).isWithin(it) } }, new)
    }

    private fun notMoved(notes: List<String>, new: Set<String>): Set<String> {
        if (notes.isEmpty()) return emptySet()
        val committed = GitTree.filesOf(repository, repository.resolve(Constants.HEAD))
        val blobs = notes.filter { it in committed }.associateWith { committed.getValue(it).blob }

        val sizes = repository.newObjectReader().use { reader ->
            blobs.values.mapTo(mutableSetOf()) { reader.getObjectSize(it, Constants.OBJ_BLOB) }
        }

        val arrived = new
            .map { File(vault, it) }
            .filter { it.isFile && it.length() in sizes && !OnlineFiles.isOnlineOnly(it) }
            .mapNotNullTo(mutableListOf(), ::blobOf)

        return blobs.keys.filterNotTo(mutableSetOf()) { arrived.remove(blobs[it]) }
    }

    private fun blobOf(file: File): ObjectId? = try {
        file.inputStream().use { ObjectInserter.Formatter().idFor(Constants.OBJ_BLOB, file.length(), it) }
    } catch (_: IOException) {
        null
    }

    private companion object {
        const val ONE = 1
    }
}
