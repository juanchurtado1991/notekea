package app.notekea.core.notes.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.yield

/** Always suspends once, as the real adapter's switch to IO does, so a cancelled caller stops there. */
class Gate {
    private val isOpen = MutableStateFlow(true)

    fun close() {
        isOpen.value = false
    }

    fun open() {
        isOpen.value = true
    }

    suspend fun pass() {
        yield()
        isOpen.first { it }
    }
}
