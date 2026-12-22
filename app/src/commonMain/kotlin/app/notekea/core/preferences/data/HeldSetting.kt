package app.notekea.core.preferences.data

import app.notekea.core.domain.AppDispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * A value of the settings file, read once on the first [observe] and then held, so every window sees each [save] at
 * once. Saves go one at a time, in the order asked: two quick changes never leave the file on one and the windows
 * on the other.
 */
class HeldSetting<T : Any>(
    private val dispatchers: AppDispatchers,
    private val read: () -> T,
    private val write: (T) -> Unit
) {
    private val current = MutableStateFlow<T?>(null)
    private val saving = Mutex()

    fun observe(): Flow<T> = flow {
        if (current.value == null) {
            current.compareAndSet(
                null,
                withContext(dispatchers.io) { read() }
            )
        }

        emitAll(current.filterNotNull())
    }

    suspend fun save(value: T) = saving.withLock {
        withContext(dispatchers.io) { write(value) }
        current.value = value
    }

    /**
     * The value [change]d from the one held at the time, in turn with the other saves, so two windows' changes both
     * stay; nothing is written when it does not change.
     */
    suspend fun update(change: (T) -> T) = saving.withLock {
        val held = current.value ?: withContext(dispatchers.io) { read() }
        val changed = change(held)
        if (changed != held) withContext(dispatchers.io) { write(changed) }
        current.value = changed
    }
}
