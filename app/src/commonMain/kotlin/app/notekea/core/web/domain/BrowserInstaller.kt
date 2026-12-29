package app.notekea.core.web.domain

import kotlinx.coroutines.flow.StateFlow

/** The browser Notekea downloads to read web pages with, for a system that has none installed. */
interface BrowserInstaller {
    val state: StateFlow<BrowserState>

    /** Looks again at what is installed: the person may have installed or removed a browser meanwhile. */
    fun check()

    /** Downloads it, or goes on from the bytes already downloaded; [state] says so by the time it returns. */
    fun start()

    /** Stops the download and keeps its bytes for [start]. */
    fun pause()

    /** Stops the download and deletes what it downloaded. */
    fun cancel()

    /** Deletes the downloaded browser; the system's own is never touched. */
    fun delete()
}
