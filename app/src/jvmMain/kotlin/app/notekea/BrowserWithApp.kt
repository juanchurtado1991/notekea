package app.notekea

import app.notekea.clips.data.ChromiumPageFetcher
import org.koin.core.Koin

/**
 * The browser that reads pages is closed and its profile deleted however the process ends, as none of those ways stops
 * Koin. A process that is killed runs nothing: the profile it left is deleted as the next one starts.
 */
internal object BrowserWithApp {
    fun install(koin: Koin) {
        Thread.ofVirtual().start { koin.getOrNull<ChromiumPageFetcher>()?.sweep() }

        Runtime.getRuntime().addShutdownHook(
            Thread { koin.getOrNull<ChromiumPageFetcher>()?.close() }
        )
    }
}
