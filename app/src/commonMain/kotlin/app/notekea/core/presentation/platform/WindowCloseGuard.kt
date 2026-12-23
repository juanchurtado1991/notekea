package app.notekea.core.presentation.platform

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Work that must finish before the window closes (the editor saving a note). Each handler gets [HANDLER_TIMEOUT], so a
 * stuck disk never keeps the app from closing. UI thread only.
 */
@Stable
class WindowCloseGuard {
    private val handlers = mutableListOf<suspend () -> Boolean>()

    /** Waiting for whether to close and lose text no disk took ([WindowCloseQuestion]); null while nothing is asked. */
    var question by mutableStateOf<CompletableDeferred<Boolean>?>(null)
        private set

    // Whether nobody can answer [question]: the window that shows it failed.
    private var isUnanswerable = false

    /** Runs every registered handler, the most recent first; false when one could not keep the person's text. */
    suspend fun beforeClose(): Boolean = handlers
        .asReversed()
        .toList()
        .map { handler -> handler() }
        .all { it }

    /** [beforeClose], asking when text would be lost: whether to close. */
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

    /** The window failed and can draw nothing: a close asks no more, and one already asking goes on. */
    fun stopAsking() {
        isUnanswerable = true
        question?.complete(true)
    }

    /**
     * [handler] says whether it kept everything it holds; [isKeptWhenLate] is its answer when its time runs out: false
     * for one that keeps the person's text, true for one that only waits for work.
     */
    fun register(isKeptWhenLate: Boolean, handler: suspend () -> Boolean): () -> Unit = add {
        withTimeoutOrNull(HANDLER_TIMEOUT) { handler() } ?: isKeptWhenLate
    }

    /** [part], the guard of a part of the window: each of its handlers keeps a time and an answer of its own. */
    fun register(part: WindowCloseGuard): () -> Unit = add { part.beforeClose() }

    private fun add(handler: suspend () -> Boolean): () -> Unit {
        handlers += handler
        return { handlers -= handler }
    }

    companion object {
        val HANDLER_TIMEOUT = 3.seconds
    }
}
