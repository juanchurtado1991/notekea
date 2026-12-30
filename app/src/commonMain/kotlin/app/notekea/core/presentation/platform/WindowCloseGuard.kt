package app.notekea.core.presentation.platform

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** Each handler gets a timeout, so a stuck disk never keeps the app from closing. */
@Stable
class WindowCloseGuard {
    private val handlers = mutableListOf<suspend () -> Boolean>()

    var question by mutableStateOf<CompletableDeferred<Boolean>?>(null)
        private set

    // Whether nobody can answer [question] because the window that shows it failed.
    private var isUnanswerable = false

    suspend fun beforeClose(): Boolean = handlers
        .asReversed()
        .toList()
        .map { handler -> handler() }
        .all { it }

    suspend fun mayClose(): Boolean {
        if (beforeClose() || isUnanswerable) return true
        val asked = CompletableDeferred<Boolean>()
        question = asked

        return try {
            asked.await()
        } finally {
            question = null
        }
    }

    fun stopAsking() {
        isUnanswerable = true
        question?.complete(true)
    }

    /**
     * [isKeptWhenLate] is the answer on timeout: false for a handler keeping the person's text, true for one only
     * waiting.
     */
    fun register(isKeptWhenLate: Boolean, handler: suspend () -> Boolean): () -> Unit = add {
        withTimeoutOrNull(HANDLER_TIMEOUT) { handler() } ?: isKeptWhenLate
    }

    fun register(part: WindowCloseGuard): () -> Unit = add { part.beforeClose() }

    private fun add(handler: suspend () -> Boolean): () -> Unit {
        handlers += handler
        return { handlers -= handler }
    }

    companion object {
        val HANDLER_TIMEOUT = 3.seconds
    }
}
