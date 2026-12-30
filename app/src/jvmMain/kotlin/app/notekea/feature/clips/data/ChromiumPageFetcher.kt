package app.notekea.feature.clips.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.web.domain.PageBrowser
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.data.browser.BrowserLauncher
import app.notekea.feature.clips.data.browser.RunningBrowser
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.PageFetcher
import java.net.UnknownHostException
import java.time.Duration
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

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

    private fun FetchedPage.askedAs(written: String, asked: HttpUrl): FetchedPage {
        val isSame = this.url == asked.newBuilder().fragment(null).toString()
        return if (isSame) copy(url = written) else this
    }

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

    fun sweep() = launcher.sweep()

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
