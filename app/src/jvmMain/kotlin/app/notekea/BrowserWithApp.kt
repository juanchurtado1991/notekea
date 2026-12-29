package app.notekea

import app.notekea.clips.data.ChromiumPageFetcher
import co.touchlab.kermit.Logger
import org.koin.core.Koin

/**
 * The browser that reads pages is closed and its profile deleted however the process ends, as none of those ways stops
 * Koin. A process that is killed runs nothing: the profile it left is deleted as the next one starts.
 */
internal object BrowserWithApp {
    private const val LOG_TAG = "BrowserWithApp"
    private val logger = Logger.withTag(LOG_TAG)

    fun install(koin: Koin) {
        Thread.ofVirtual().start {
            runCatching { koin.getOrNull<ChromiumPageFetcher>()?.sweep() }
                .onFailure { logger.w(it) { "What an earlier browser left could not be looked for" } }
        }

        Runtime.getRuntime().addShutdownHook(
            Thread { koin.getOrNull<ChromiumPageFetcher>()?.close() }
        )
    }
}
