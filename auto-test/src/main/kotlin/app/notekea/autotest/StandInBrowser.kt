package app.notekea.autotest

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.core.web.domain.BrowserState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * The browser web pages are read with, in a case: the [real] one of this computer, until the case takes it away with
 * [remove]; its download is then done at once, with nothing downloaded.
 */
class StandInBrowser(
    private val real: BrowserInstaller,
    dispatchers: AppDispatchers
) : BrowserInstaller by real,
    AutoCloseable {
    private val scope = CoroutineScope(dispatchers.default)
    private val pretended = MutableStateFlow<BrowserState?>(null)

    override val state: StateFlow<BrowserState> = combine(real.state, pretended) { found, inItsPlace ->
        inItsPlace ?: found
    }.stateIn(scope, SharingStarted.Eagerly, real.state.value)

    /** Whether the case took it away and has not downloaded another. */
    val isMissing: Boolean get() = pretended.value?.isReady == false

    fun remove() {
        pretended.value = BrowserState(SIZE)
    }

    override fun start() = pretend(true) { real.start() }

    override fun delete() = pretend(false) { real.delete() }

    private fun pretend(isDownloaded: Boolean, inTheReal: () -> Unit) {
        val state = pretended.value ?: return inTheReal()
        pretended.value = state.copy(isDownloaded = isDownloaded)
    }

    override fun close() = scope.cancel()

    companion object {
        /** The button that downloads it, with the size it says. */
        const val DOWNLOAD = "Download the browser · 132 MB"
        private const val SIZE = 132_000_000L
    }
}
