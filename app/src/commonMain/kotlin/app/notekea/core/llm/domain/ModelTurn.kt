package app.notekea.core.llm.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull

/** The memory that two large models would need at once and a computer may not have: whoever has the turn has it. */
class ModelTurn {
    private val mutex = Mutex()
    private val waiting = MutableStateFlow(0)

    val isWanted: Boolean get() = waiting.value > 0

    fun tryTake(): Boolean = mutex.tryLock()

    /** In order of arrival. */
    suspend fun take() {
        if (tryTake()) return
        waiting.update { it + 1 }

        try {
            mutex.lock()
        } finally {
            waiting.update { it - 1 }
        }
    }

    fun giveBack() = mutex.unlock()

    /** Ends once a model unused for [idleMillis] can go, or sooner when another one waits for its memory. */
    suspend fun awaitUnused(idleMillis: Long) {
        val pause = minOf(PAUSE_MILLIS, idleMillis)
        delay(pause)
        withTimeoutOrNull(idleMillis - pause) { waiting.first { it > 0 } }
    }

    private companion object {
        // Between two steps of an answer, or a question and the next one, loading it again would take longer.
        const val PAUSE_MILLIS = 30_000L
    }
}
