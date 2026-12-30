package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import java.io.File
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import org.eclipse.jgit.lib.Constants

/** A sync killed midway leaves the lock of what it was writing, and Git refuses to write it again; an old one is nobody's. */
internal object StaleLocks {
    private val logger = Logger.withTag("Sync")
    private val STALE_AFTER = 5.minutes
    private const val LOCK = "lock"
    private const val REFS = "refs"

    fun clear(vault: File, now: Instant) {
        val gitDir = File(vault, Constants.DOT_GIT)
        val own = gitDir.listFiles().orEmpty().asSequence()

        (own + File(gitDir, REFS).walkTopDown())
            .filter { it.isFile && it.extension == LOCK && isStale(it, now) }
            .forEach {
                it.delete()
                logger.w { "A Git lock left by an earlier sync was removed" }
            }
    }

    private fun isStale(lock: File, now: Instant): Boolean =
        now.toEpochMilliseconds() - lock.lastModified() > STALE_AFTER.inWholeMilliseconds
}
