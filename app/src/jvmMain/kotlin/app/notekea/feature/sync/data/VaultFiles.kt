package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.treewalk.AbstractTreeIterator
import org.eclipse.jgit.treewalk.FileTreeIterator

/**
 * The vault by what its files hold. Git takes one length and one time for "not changed", and a rename, a copy or a
 * restored backup gives a path another text with both. Every file is read, but those [seen] and not changed since.
 */
internal class VaultFiles : FileTreeIterator {
    private val seen: SeenFiles?
    private var answered: Entry? = null
    private var known: ObjectId? = null

    constructor(repository: Repository, seen: SeenFiles? = null) : super(repository) {
        this.seen = seen
    }

    private constructor(parent: VaultFiles, folder: File) :
        super(parent, folder, parent.fs, parent.fileModeStrategy) {
        seen = parent.seen
    }

    override fun enterSubtree(): AbstractTreeIterator = VaultFiles(this, (current() as FileEntry).file)

    override fun compareMetadata(entry: DirCacheEntry): MetadataDiff {
        val difference = super.compareMetadata(entry)
        val isTrusted = difference == MetadataDiff.EQUAL && !entry.isAssumeValid
        return if (isTrusted) MetadataDiff.SMUDGED else difference
    }

    override fun idBuffer(): ByteArray {
        if (answered !== current()) {
            answered = current()
            known = seen?.let(::idOf)
        }

        val id = known ?: return super.idBuffer()
        return ByteArray(Constants.OBJECT_ID_LENGTH).also { id.copyRawTo(it, 0) }
    }

    override fun idOffset(): Int = if (answered === current() && known != null) 0 else super.idOffset()

    // What a filter of the person's own makes of a file may change with the filter.
    private fun idOf(seen: SeenFiles): ObjectId? {
        val isPlain = entryFileMode.objectType == Constants.OBJ_BLOB && entryFileMode != FileMode.SYMLINK
        if (!isPlain || cleanFilterCommand != null) return null
        val path = entryPathString
        val reading = eolStreamType?.name ?: return null
        val identity = FileIdentity.of((current() as FileEntry).file) ?: return null
        seen.blobOf(path, identity, reading)?.let { return it }

        val read = ObjectId.fromRaw(super.idBuffer(), super.idOffset())
        if (read != ObjectId.zeroId()) seen.remember(path, identity, reading, read)
        return read
    }

    companion object {
        fun statusOf(git: Git): Status {
            val seen = SeenFiles(git.repository.directory)

            return git
                .status()
                .setWorkingTreeIt(VaultFiles(git.repository, seen))
                .call()
                .also { seen.save() }
        }
    }
}
