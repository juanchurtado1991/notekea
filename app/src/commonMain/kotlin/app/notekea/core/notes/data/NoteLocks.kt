package app.notekea.core.notes.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the writes of a note one at a time, and none under way while an entry moves or goes to the trash: a save that
 * comes after finds its note gone instead of making it again. Shared by whatever writes, moves or trashes notes.
 */
class NoteLocks {
    // A few locks for every path.
    private val locks = List(LOCKS) { Mutex() }

    /** Runs [action] with no other write to [path], nor any move, under way. Never called from another action. */
    suspend fun <T> writing(path: RelativePath, action: suspend () -> T): T = lockOf(path).withLock { action() }

    /** Runs [action] with no write under way: a folder takes every note in it along. Taken always in one order. */
    suspend fun <T> moving(action: suspend () -> T): T = locks.foldRight(action) { lock, inner ->
        { lock.withLock { inner() } }
    }()

    private fun lockOf(path: RelativePath): Mutex = locks[nameKeyOf(path.value).hashCode().mod(LOCKS)]

    private companion object {
        const val LOCKS = 64
    }
}
