package app.notekea.editor.presentation.view

import androidx.compose.runtime.Stable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * How a pane is asked to scroll its note to its foot, where the note's connections are: the chat's "show backlinks"
 * asks ([reveal]) and the note's list scrolls ([onReveal]).
 */
@Stable
class FootReveal {
    private val requests = Channel<Unit>(capacity = Channel.CONFLATED)

    /** Asks the note's list to scroll to its foot. */
    fun reveal() {
        requests.trySend(element = Unit)
    }

    /**
     * Runs [scroll] for every request, until the note's list leaves the screen. Each in its own job: the person
     * scrolling meanwhile cancels that one, not the requests after it.
     */
    suspend fun onReveal(scroll: suspend () -> Unit) = coroutineScope {
        for (request in requests) launch { scroll() }
    }
}
