package app.notekea.autotest

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.core.web.domain.BrowserState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private val shown = MutableStateFlow(real.state.value)

    @Volatile
    private var isPretended = false

    override val state: StateFlow<BrowserState> = shown.asStateFlow()

    /** Whether the case took it away and has not downloaded another. */
    val isMissing: Boolean get() = isPretended && !shown.value.isReady

    init {
        scope.launch { real.state.collect { showReal() } }
    }

    private fun showReal() {
        if (!isPretended) shown.value = real.state.value
    }

    fun remove() {
        isPretended = true
        shown.value = BrowserState(SIZE)
    }

    override fun start() = pretend(true) { real.start() }

    override fun delete() = pretend(false) { real.delete() }

    private fun pretend(isDownloaded: Boolean, inTheReal: () -> Unit) {
        if (isPretended) return shown.update { it.copy(isDownloaded = isDownloaded) }
        inTheReal()
        showReal()
    }

    override fun close() = scope.cancel()

    companion object {
        /** The button that downloads it, with the size it says. */
        const val DOWNLOAD = "Download the browser · 132 MB"
        private const val SIZE = 132_000_000L
    }
}
