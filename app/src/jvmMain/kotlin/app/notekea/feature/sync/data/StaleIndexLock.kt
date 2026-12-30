package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import org.eclipse.jgit.lib.Constants
import java.io.File
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A sync killed midway leaves index.lock and Git refuses every commit; an old one is nobody's. */
internal object StaleIndexLock {
    private val logger = Logger.withTag("Sync")
    private val STALE_AFTER = 5.minutes
    private const val INDEX_LOCK = "index.lock"

    fun clear(vault: File, now: Instant) {
        val lock = File(vault, "${Constants.DOT_GIT}/$INDEX_LOCK")
        val age = now.toEpochMilliseconds() - lock.lastModified()
        val isStale = lock.isFile && age > STALE_AFTER.inWholeMilliseconds
        if (!isStale) return
        lock.delete()
        logger.w { "A Git lock left by an earlier sync was removed" }
    }
}
