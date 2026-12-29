package app.notekea.clips.data

import app.notekea.clips.data.browser.BrowserLauncher
import app.notekea.clips.data.browser.RunningBrowser
import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.web.domain.PageBrowser
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.UnknownHostException
import java.time.Duration

/**
 * [PageFetcher] with a Chromium browser, the only way Notekea reads a page: one browser for all that is read inside
 * the same [kept], or for one page alone.
 */
class ChromiumPageFetcher internal constructor(
    private val launcher: BrowserLauncher,
    private val dispatchers: AppDispatchers
) : PageFetcher,
    PageBrowser {
    private val changing = Mutex()
    private var keepers = 0
    private var browser: RunningBrowser? = null

    override suspend fun <T> kept(block: suspend () -> T): T {
        changing.withLock { keepers += 1 }

        try {
            return block()
        } finally {
            withContext(NonCancellable + dispatchers.io) {
                changing.withLock {
                    keepers -= 1
                    if (keepers == 0) closeBrowser()
                }
            }
        }
    }

    override suspend fun fetch(url: String): Outcome<FetchedPage, PageProblem> {
        val address = LinkAddress.encoded(url.trim()).toHttpUrlOrNull()
            ?: return Outcome.Failure(PageProblem.BAD_ADDRESS)

        // Said with no browser needed; the guard refuses it again when the browser connects.
        if (isLocal(address.host)) return Outcome.Failure(PageProblem.LOCAL_ADDRESS)

        return kept {
            withContext(dispatchers.io) {
                when (val ready = readyBrowser()) {
                    is Outcome.Failure -> ready
                    is Outcome.Success -> ready.value.read(address).map { page -> page.askedAs(url, address) }
                }
            }
        }
    }

    private suspend fun isLocal(host: String): Boolean = withContext(dispatchers.io) {
        try {
            LocalRefusingDns().lookup(host)
            false
        } catch (exception: UnknownHostException) {
            exception is LocalRefusingDns.Refused
        }
    }

    // A page that was not moved keeps the address as it was written, which the callers know it by.
    private fun FetchedPage.askedAs(written: String, asked: HttpUrl): FetchedPage {
        val isSame = this.url == asked.newBuilder().fragment(null).toString()
        return if (isSame) copy(url = written) else this
    }

    // The browser running, or one started; one that ended by itself is cleared away first.
    private suspend fun readyBrowser(): Outcome<RunningBrowser, PageProblem> = changing.withLock {
        browser?.takeUnless { it.isOver }?.let { return Outcome.Success(it) }
        closeBrowser()

        val launched = launcher.launch()
        if (launched is Outcome.Success) browser = launched.value
        launched
    }

    private fun closeBrowser() {
        browser?.close()
        browser = null
    }

    /** Deletes what a Notekea that was killed left of its browser; one still held waits for the next browser started. */
    fun sweep() = launcher.sweep()

    /**
     * Ends the browser whatever is being read, in [CLOSE_LIMIT] at most; one still starting, or that takes longer, is
     * left to end with Notekea.
     */
    fun close() {
        Thread
            .ofPlatform()
            .daemon()
            .start { runBlocking { changing.withLock { closeBrowser() } } }
            .join(CLOSE_LIMIT)
    }

    private companion object {
        val CLOSE_LIMIT = Duration.ofSeconds(5)
    }
}
