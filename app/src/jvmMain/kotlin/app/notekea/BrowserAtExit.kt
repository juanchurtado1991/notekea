package app.notekea

import app.notekea.clips.data.ChromiumPageFetcher
import org.koin.core.Koin

/**
 * The browser that reads pages is closed and its profile deleted however the process ends, as none of those ways stops
 * Koin; a process that is killed runs nothing, and leaves the profile for the next browser to delete.
 */
internal object BrowserAtExit {
    fun install(koin: Koin) {
        Runtime.getRuntime().addShutdownHook(
            Thread { koin.getOrNull<ChromiumPageFetcher>()?.close() }
        )
    }
}
