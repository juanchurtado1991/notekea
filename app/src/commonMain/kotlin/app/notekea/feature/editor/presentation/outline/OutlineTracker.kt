package app.notekea.feature.editor.presentation.outline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.notes.domain.text.OutlineHeading
import kotlinx.coroutines.channels.Channel

@Stable
class OutlineTracker {
    var current by mutableIntStateOf(NONE)

    private val requests = Channel<OutlineHeading>(Channel.CONFLATED)

    fun reveal(heading: OutlineHeading) {
        requests.trySend(heading)
    }

    suspend fun onReveal(scroll: suspend (OutlineHeading) -> Unit) {
        for (heading in requests) scroll(heading)
    }

    companion object {
        const val NONE = -1
    }
}
