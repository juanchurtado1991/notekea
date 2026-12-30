package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.Stable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Stable
class FootReveal {
    private val requests = Channel<Unit>(Channel.CONFLATED)

    fun reveal() {
        requests.trySend(Unit)
    }

    /** Each scroll runs in its own job, so scrolling by hand cancels only that one. */
    suspend fun onReveal(scroll: suspend () -> Unit) = coroutineScope {
        for (request in requests) launch { scroll() }
    }
}
