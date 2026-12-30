package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import java.io.File
import org.eclipse.jgit.lib.Constants

/**
 * The locks a sync leaves in a repository when it is killed, which would stop Git there for good. Those already there
 * when it began are of another program, as is any lock of the index that Notekea did not write down as its own.
 */
internal class LeftLocks(private val gitDir: File) {
    private val logger = Logger.withTag("Sync")
    private val record = File(gitDir, RECORD)

    fun begin() {
        // One that could not be cleared keeps what it knew.
        if (!record.exists()) record.writeText(locks().joinToString("\n", transform = ::nameOf))
    }

    fun end() {
        record.delete()
    }

    fun clear() {
        HeldIndex.clear(gitDir)
        if (!record.isFile) return
        val others = record.readLines().toSet()

        locks()
            .filter { nameOf(it) !in others && !HeldIndex.isLock(it) && it.delete() }
            .forEach { logger.w { "A Git lock left by an earlier sync was removed: ${it.name}" } }

        record.delete()
    }

    private fun locks(): List<File> = (gitDir.listFiles().orEmpty().asSequence() + File(gitDir, REFS).walkTopDown())
        .filter { it.isFile && it.extension == LOCK }
        .toList()

    private fun nameOf(lock: File): String = lock.relativeTo(gitDir).invariantSeparatorsPath

    private companion object {
        const val RECORD = "notekea-working"
        const val LOCK = "lock"
        val REFS: String = Constants.R_REFS.removeSuffix("/")
    }
}
