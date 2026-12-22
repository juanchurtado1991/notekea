package app.notekea.editor.presentation.outline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.notes.domain.OutlineHeading
import kotlinx.coroutines.channels.Channel

/**
 * What the editor and its outline share while scrolling: the [current] heading at the top of the view, and the headings
 * the outline asks to [reveal]. Both are about the view, so they live in the screen, not the ViewModel.
 */
@Stable
class OutlineTracker {
    /** The index of the heading the view is in, or [NONE] above the first heading. */
    var current by mutableIntStateOf(NONE)

    private val requests = Channel<OutlineHeading>(Channel.CONFLATED)

    /** Asks the editor to scroll so [heading] sits at the top of its view. */
    fun reveal(heading: OutlineHeading) {
        requests.trySend(heading)
    }

    /** Runs [scroll] for every heading asked for, until the editor leaves the screen. */
    suspend fun onReveal(scroll: suspend (OutlineHeading) -> Unit) {
        for (heading in requests) scroll(heading)
    }

    companion object {
        const val NONE = -1
    }
}
