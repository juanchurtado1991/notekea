package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemovals
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import okio.FileSystem
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.ObjectInserter

/**
 * What the last commit holds and the vault's folder does not. One is a deletion; several that the app neither moved nor
 * deleted, and that are nowhere else in the vault, may be a disk or a folder that failed, so the person is asked.
 */
internal class MissingNotes(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val listings = mutableMapOf<File, Set<String>>()

    fun goneOf(status: Status, agreed: Set<String>): Set<String> {
        // In a folder that lists its names and opens none, Git calls its files modified.
        val unseen = (status.missing + status.removed + status.modified).filterNot { exists(File(vault, it)) }
        val gone = unseen.toSet() - JGitExclude.leftOut(git)
        val deleted = gone.filterNotTo(mutableSetOf(), ::isInCloud)

        ask(deleted - agreed, status.untracked)
        return deleted
    }

    private fun ask(deleted: Set<String>, new: Set<String>) {
        if (deleted.size <= ONE) return
        val made = AppRemovals(FileSystem.SYSTEM).of(vault.path)

        val unexplained = deleted
            .map(::RelativePath)
            .filterNot { note -> note.isHidden || made.any { note.isWithin(it) } }
            .map { it.value }

        val lost = notMoved(unexplained, new)
        if (lost.size > ONE) throw NotesGone(lost.sorted())
    }

    private fun notMoved(notes: List<String>, new: Set<String>): List<String> {
        if (notes.size <= ONE) return notes
        val committed = GitTree.filesOf(repository, repository.resolve(Constants.HEAD))
        val blobs = notes.associateWith { committed[it]?.blob }

        val sizes = repository.newObjectReader().use { reader ->
            blobs.values.filterNotNull().mapTo(mutableSetOf()) { reader.getObjectSize(it, Constants.OBJ_BLOB) }
        }

        val arrived = new
            .map { File(vault, it) }
            .filter { it.isFile && it.length() in sizes }
            .mapTo(mutableListOf(), ::blobOf)

        return notes.filterNot { arrived.remove(blobs[it]) }
    }

    private fun blobOf(file: File): ObjectId? = file.inputStream().use {
        ObjectInserter.Formatter().idFor(Constants.OBJ_BLOB, file.length(), it)
    }

    // iCloud leaves ".Note.md.icloud" where it took "Note.md" to its servers.
    private fun isInCloud(path: String): Boolean {
        var folder = vault

        path.split(RelativePath.SEPARATOR).forEach { name ->
            val names = listings.getOrPut(folder) { folder.list()?.toSet() ?: throw unreadable(folder) }
            if ("$HIDDEN_PREFIX$name$IN_CLOUD" in names) return true
            if (name !in names) return false

            val child = File(folder, name)
            if (!exists(child)) throw unreadable(folder)
            if (!Files.isDirectory(child.toPath(), LinkOption.NOFOLLOW_LINKS)) return false
            folder = child
        }

        return false
    }

    private fun unreadable(folder: File) = FolderUnreadable(folder.relativeTo(vault).invariantSeparatorsPath)

    private fun exists(file: File): Boolean = Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    companion object {
        private const val ONE = 1
        private const val HIDDEN_PREFIX = "."
        private const val IN_CLOUD = ".icloud"

        fun forgetMade(git: Git) = AppRemovals(FileSystem.SYSTEM).forget(git.repository.workTree.path)
    }
}
