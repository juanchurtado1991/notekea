package app.notekea.chat.eval

import app.notekea.clips.data.ChromiumPageFetcher
import app.notekea.clips.data.KtorResultsPage
import app.notekea.clips.data.browser.BrowserLauncher
import app.notekea.clips.data.browser.DevTools
import app.notekea.clips.data.browser.InstalledBrowsers
import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.nio.file.Path

/**
 * The web as the app reads it, for [RecordedPageFetcher] to record: a page with the installed browser, and the search's
 * list of results with the search's own request. Nothing of it starts while recorded pages are replayed.
 */
internal class LivePages(dispatchers: JvmAppDispatchers) : PageFetcher {
    private val environment = JvmSystemEnvironment()
    private val system = ResolvePlatformConventionsUseCase(environment)().operatingSystem
    private val results by lazy { KtorResultsPage(KtorResultsPage.client(), dispatchers) }

    private val browser by lazy {
        ChromiumPageFetcher(
            BrowserLauncher(
                InstalledBrowsers(system, environment)::first,
                system,
                Path.of("build/browser-profiles").toAbsolutePath(),
                DevTools.client()
            ),
            dispatchers
        )
    }

    override suspend fun fetch(url: String): Outcome<FetchedPage, PageProblem> {
        val isSearch = url.toHttpUrlOrNull()?.host == "html.duckduckgo.com"
        if (!isSearch) return browser.fetch(url)

        return when (val list = results.at(url)) {
            is Outcome.Success -> Outcome.Success(FetchedPage(url, list.value))

            is Outcome.Failure -> Outcome.Failure(
                if (list.error == WebSearchProblem.BLOCKED) PageProblem.REFUSED else PageProblem.OFFLINE
            )
        }
    }
}
