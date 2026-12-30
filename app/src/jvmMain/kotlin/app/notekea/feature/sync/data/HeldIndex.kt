package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.lib.Repository

/** Git's index while only Notekea writes it. Which lock is its own is written down, for when it is killed with it. */
internal object HeldIndex {
    private const val MARK = "notekea-index"
    private const val LOCK = "index.lock"
    private const val SEPARATOR = " "

    fun <T> of(repository: Repository, block: (DirCache) -> T): T {
        val index = repository.lockDirCache()
        val mark = File(repository.directory, MARK)

        try {
            identityOf(repository.directory)?.let(mark::writeText)
            return block(index)
        } finally {
            index.unlock()
            mark.delete()
        }
    }

    fun isLock(file: File): Boolean = file.name == LOCK

    /** Only once no Notekea works in this repository. */
    fun clear(gitDir: File) {
        val mark = File(gitDir, MARK)
        if (!mark.isFile) return
        if (mark.readText() == identityOf(gitDir)) File(gitDir, LOCK).delete()
        mark.delete()
    }

    private fun identityOf(gitDir: File): String? =
        FileIdentity.of(File(gitDir, LOCK))?.let { "${it.disk}$SEPARATOR${it.file}" }
}
