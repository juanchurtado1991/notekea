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

class StandInBrowser(private val real: BrowserInstaller, dispatchers: AppDispatchers) :
    BrowserInstaller by real,
    AutoCloseable {
    private val scope = CoroutineScope(dispatchers.default)
    private val shown = MutableStateFlow(real.state.value)

    @Volatile
    private var isPretended = false

    override val state: StateFlow<BrowserState> = shown.asStateFlow()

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
        const val DOWNLOAD = "Download the browser · 132 MB"
        private const val SIZE = 132_000_000L
    }
}
