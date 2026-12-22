package app.notekea.editor.presentation.view

import androidx.compose.runtime.Stable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * How a pane is asked to scroll its note to its foot, where the connections are: [reveal] asks, the note's list scrolls
 * in [onReveal].
 */
@Stable
class FootReveal {
    private val requests = Channel<Unit>(Channel.CONFLATED)

    fun reveal() {
        requests.trySend(Unit)
    }

    /**
     * Runs [scroll] for every request until the note's list leaves the screen, each in its own job, so scrolling by
     * hand cancels only that one.
     */
    suspend fun onReveal(scroll: suspend () -> Unit) = coroutineScope {
        for (request in requests) launch { scroll() }
    }
}
