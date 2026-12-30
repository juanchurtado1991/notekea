package app.notekea

import app.notekea.feature.clips.data.ChromiumPageFetcher
import co.touchlab.kermit.Logger
import org.koin.core.Koin

/**
 * Closed however the process ends, as none of those ways stops Koin; a killed process's profile is deleted at next
 * start.
 */
internal object BrowserWithApp {
    private const val LOG_TAG = "BrowserWithApp"
    private val logger = Logger.withTag(LOG_TAG)

    fun install(koin: Koin) {
        Thread.ofVirtual().start {
            runCatching { koin.getOrNull<ChromiumPageFetcher>()?.sweep() }
                .onFailure { logger.w(it) { "What an earlier browser left could not be looked for" } }
        }

        Runtime.getRuntime().addShutdownHook(Thread { koin.getOrNull<ChromiumPageFetcher>()?.close() })
    }
}
