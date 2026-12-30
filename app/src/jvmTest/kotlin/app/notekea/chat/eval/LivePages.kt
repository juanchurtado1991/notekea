package app.notekea.chat.eval

import app.notekea.core.common.Outcome
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.clips.data.ChromiumPageFetcher
import app.notekea.feature.clips.data.KtorResultsPage
import app.notekea.feature.clips.data.browser.BrowserLauncher
import app.notekea.feature.clips.data.browser.InstalledBrowsers
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.PageFetcher
import java.nio.file.Path
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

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
                Path.of("build/browser-profiles").toAbsolutePath()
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
