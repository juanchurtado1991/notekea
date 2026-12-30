package app.notekea.feature.sync.data

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.dircache.DirCacheEditor
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.dircache.DirCacheIterator
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectInserter
import org.eclipse.jgit.treewalk.NameConflictTreeWalk
import org.eclipse.jgit.treewalk.TreeWalk.OperationType
import org.eclipse.jgit.treewalk.filter.PathFilterGroup

/** What a commit is to hold, in the [index] held for it. */
internal class Staging(private val git: Git, private val index: DirCache) {
    private val repository = git.repository

    /** Those of [changed] no program lets read stay as committed, and are given back. */
    fun stage(changed: Set<String>, gone: Set<String>, left: Set<String>): Set<String> {
        val unread = mutableSetOf<String>()
        val written = if (changed.isEmpty()) emptyList() else read(changed, unread)
        val editor = index.editor()
        written.forEach { editor.add(Written(it)) }
        gone.forEach { editor.add(DirCacheEditor.DeletePath(it)) }
        putBack(left + unread, editor)
        editor.finish()
        return unread
    }

    // Staged by another Git, what is left out would go in this commit.
    private fun putBack(paths: Set<String>, editor: DirCacheEditor) {
        val committed = GitTree.filesOf(repository, repository.resolve(Constants.HEAD))

        paths.filter { index.getEntry(it)?.objectId != committed[it]?.blob }.forEach { path ->
            editor.add(committed[path]?.let { Committed(path, it) } ?: DirCacheEditor.DeletePath(path))
        }
    }

    private fun read(paths: Set<String>, unread: MutableSet<String>): List<DirCacheEntry> =
        NameConflictTreeWalk(repository).use { walk ->
            walk.isRecursive = true
            walk.operationType = OperationType.CHECKIN_OP
            walk.filter = PathFilterGroup.createFromStrings(paths)
            val files = VaultFiles(repository)
            walk.addTree(DirCacheIterator(index))
            files.setDirCacheIterator(walk, 0)
            walk.addTree(files)

            repository.newObjectInserter().use { inserter ->
                buildList {
                    while (walk.next()) {
                        val file = walk.getTree(1, VaultFiles::class.java) ?: continue

                        try {
                            val known = walk.getTree(0, DirCacheIterator::class.java)
                            add(entryOf(walk.pathString, file, inserter, known))
                        } catch (_: UnreadException) {
                            unread += walk.pathString
                        }
                    }

                    inserter.flush()
                }
            }
        }

    private fun entryOf(
        path: String,
        file: VaultFiles,
        inserter: ObjectInserter,
        known: DirCacheIterator?
    ): DirCacheEntry {
        val entry = DirCacheEntry(path)
        entry.fileMode = file.getIndexFileMode(known)

        if (entry.fileMode == FileMode.GITLINK) {
            entry.setObjectId(file.entryObjectId)
            return entry
        }

        if (file.isAtOnlineOnly) throw UnreadException(null)

        // Before the reading: what is saved meanwhile looks newer.
        entry.setLength(file.entryLength)
        entry.setLastModified(file.entryLastModifiedInstant)

        val length = reading { file.entryContentLength }

        reading { file.openEntryStream() }.use {
            entry.setObjectId(inserter.insert(Constants.OBJ_BLOB, length, Readable(it)))
        }

        return entry
    }

    private class Written(private val written: DirCacheEntry) : DirCacheEditor.PathEdit(written) {
        override fun apply(entry: DirCacheEntry) = entry.copyMetaData(written)
    }

    private class Committed(path: String, private val file: GitFile) : DirCacheEditor.PathEdit(path) {
        override fun apply(entry: DirCacheEntry) {
            entry.fileMode = file.mode
            entry.setObjectId(file.blob)
            entry.setLength(0)
        }
    }

    // A disk that is full fails in writing Git's side, and that stops the commit.
    private class Readable(file: InputStream) : FilterInputStream(file) {
        override fun read(): Int = reading { super.read() }

        override fun read(bytes: ByteArray, offset: Int, length: Int): Int =
            reading { super.read(bytes, offset, length) }
    }

    private class UnreadException(cause: IOException?) : IOException(cause)

    private companion object {
        inline fun <T> reading(action: () -> T): T = try {
            action()
        } catch (exception: IOException) {
            throw UnreadException(exception)
        }
    }
}
