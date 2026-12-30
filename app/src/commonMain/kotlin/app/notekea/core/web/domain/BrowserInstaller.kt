package app.notekea.core.web.domain

import kotlinx.coroutines.flow.StateFlow

interface BrowserInstaller {
    val state: StateFlow<BrowserState>

    fun check()

    fun start()

    fun pause()

    fun cancel()

    fun delete()
}
