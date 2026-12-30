package app.notekea.core.notes.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Writes to a note are serialized with moves and trash, so a late save finds it gone instead of recreating it. */
class NoteLocks {
    private val locks = List(LOCKS) { Mutex() }

    /** Never call from inside another locked action. */
    suspend fun <T> writing(path: RelativePath, action: suspend () -> T): T = lockOf(path).withLock { action() }

    /** Takes every lock, always in one order, since a folder move affects all its notes. */
    suspend fun <T> moving(action: suspend () -> T): T = locks.foldRight(action) { lock, inner ->
        { lock.withLock { inner() } }
    }()

    private fun lockOf(path: RelativePath): Mutex = locks[nameKeyOf(path.value).hashCode().mod(LOCKS)]

    private companion object {
        const val LOCKS = 64
    }
}
