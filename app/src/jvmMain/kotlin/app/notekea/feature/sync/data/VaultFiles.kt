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
 * restored backup gives a path another text with both. Without [seen], what decides what may be written over, every
 * file is read. With it, for a commit, those read before and not changed since are not, nor those kept online only,
 * which are as committed while they look it.
 */
internal class VaultFiles : FileTreeIterator {
    private val seen: SeenFiles?
    private val isOnlineOnly: (File) -> Boolean
    private var answered: Entry? = null
    private var known: ObjectId? = null

    constructor(
        repository: Repository,
        seen: SeenFiles? = null,
        isOnlineOnly: (File) -> Boolean = OnlineFiles::isOnlineOnly
    ) : super(repository) {
        this.seen = seen
        this.isOnlineOnly = isOnlineOnly
    }

    private constructor(parent: VaultFiles, folder: File) :
        super(parent, folder, parent.fs, parent.fileModeStrategy) {
        seen = parent.seen
        isOnlineOnly = parent.isOnlineOnly
    }

    /** Of the file it is at. */
    val isAtOnlineOnly: Boolean
        get() = isOnlineOnly((current() as FileEntry).file)

    override fun enterSubtree(): AbstractTreeIterator = VaultFiles(this, (current() as FileEntry).file)

    override fun compareMetadata(entry: DirCacheEntry): MetadataDiff {
        val difference = super.compareMetadata(entry)
        // Told not to look at a file, Git is obeyed in a commit, never in what may be written over.
        val isObeyed = entry.isAssumeValid && seen != null
        return if (difference == MetadataDiff.EQUAL && !isObeyed) MetadataDiff.SMUDGED else difference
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
        val file = (current() as FileEntry).file
        val identity = FileIdentity.of(file)
        identity?.let { seen.blobOf(path, it, reading) }?.let { return it }
        if (isOnlineOnly(file)) return committedAlike() ?: ObjectId.zeroId()
        if (identity == null) return null

        val read = ObjectId.fromRaw(super.idBuffer(), super.idOffset())
        if (read != ObjectId.zeroId()) seen.remember(path, identity, reading, read)
        return read
    }

    private fun committedAlike(): ObjectId? {
        val entry = getDirCacheIterator()?.dirCacheEntry ?: return null
        val isOfOneTime = entry.lastModifiedInstant == entryLastModifiedInstant
        // Git writes no length for what it saved in the same instant.
        val isOfOneLength = entry.isSmudged || entry.length.toLong() == entryLength
        return entry.objectId.takeIf { isOfOneTime && isOfOneLength }
    }

    companion object {
        fun statusOf(git: Git, isOnlineOnly: (File) -> Boolean = OnlineFiles::isOnlineOnly): Status {
            val seen = SeenFiles(git.repository.directory)

            return git
                .status()
                .setWorkingTreeIt(VaultFiles(git.repository, seen, isOnlineOnly))
                .call()
                .also { seen.save() }
        }
    }
}
