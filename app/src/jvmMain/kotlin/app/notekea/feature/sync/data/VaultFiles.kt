package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.treewalk.AbstractTreeIterator
import org.eclipse.jgit.treewalk.FileTreeIterator

/**
 * The vault with every file read. Git takes one length and one time for "not changed", and a rename, a copy or a
 * restored backup gives a path another text with both.
 */
internal class VaultFiles : FileTreeIterator {
    constructor(repository: Repository) : super(repository)

    private constructor(parent: VaultFiles, folder: File) : super(parent, folder, parent.fs, parent.fileModeStrategy)

    override fun enterSubtree(): AbstractTreeIterator = VaultFiles(this, (current() as FileEntry).file)

    override fun compareMetadata(entry: DirCacheEntry): MetadataDiff {
        val difference = super.compareMetadata(entry)
        val isTrusted = difference == MetadataDiff.EQUAL && !entry.isAssumeValid
        return if (isTrusted) MetadataDiff.SMUDGED else difference
    }

    companion object {
        fun statusOf(git: Git): Status = git
            .status()
            .setWorkingTreeIt(VaultFiles(git.repository))
            .call()
    }
}
