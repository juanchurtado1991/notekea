package app.notekea.clips.di

import app.notekea.clips.data.ChromiumPageFetcher
import app.notekea.clips.data.DuckDuckGoSearch
import app.notekea.clips.data.KtorResultsPage
import app.notekea.clips.data.ReadabilityArticleExtractor
import app.notekea.clips.data.browser.BrowserLauncher
import app.notekea.clips.data.browser.ChromiumBuild
import app.notekea.clips.data.browser.ChromiumInstaller
import app.notekea.clips.data.browser.DevTools
import app.notekea.clips.data.browser.InstalledBrowsers
import app.notekea.clips.domain.ArticleExtractor
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.KtorFileDownloader
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.core.web.domain.PageBrowser
import app.notekea.core.web.domain.WebSearchProvider
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module
import org.koin.dsl.onClose
import java.nio.file.Path

// The browser Notekea downloads, and the profiles of the ones running, each deleted with its browser.
private const val BROWSER_FOLDER = "browser"
private const val PROFILES_FOLDER = "browser-profiles"

/**
 * Web clips on the desktop: a Chromium browser reads the page, Readability4J takes the article out of it; and web
 * search.
 */
val jvmClipsModule = module {
    single(qualifier = named<DevTools>()) { DevTools.client() } onClose { it?.close() }
    single(qualifier = named<KtorResultsPage>()) { KtorResultsPage.client() } onClose { it?.close() }

    single {
        val conventions = get<PlatformConventions>()

        ChromiumInstaller(
            installed = InstalledBrowsers(system = conventions.operatingSystem, environment = get()),
            build = ChromiumBuild.of(
                system = conventions.operatingSystem,
                architecture = System.getProperty("os.arch").orEmpty()
            ),
            archives = ArchiveInstaller(
                client = get(qualifier = named<KtorFileDownloader>()),
                root = Path.of(conventions.appDataDirectory, BROWSER_FOLDER),
                dispatchers = get()
            ),
            dispatchers = get(),
            clock = get()
        )
    } onClose { it?.close() } bind BrowserInstaller::class

    single {
        val conventions = get<PlatformConventions>()

        ChromiumPageFetcher(
            launcher = BrowserLauncher(
                browserOf = get<ChromiumInstaller>()::browser,
                system = conventions.operatingSystem,
                profiles = Path.of(conventions.appDataDirectory, PROFILES_FOLDER),
                client = get(qualifier = named<DevTools>())
            ),
            dispatchers = get()
        )
    } onClose { it?.close() } binds arrayOf(PageFetcher::class, PageBrowser::class)

    single<ArticleExtractor> { ReadabilityArticleExtractor() }

    single<WebSearchProvider> {
        DuckDuckGoSearch(
            resultsAt = KtorResultsPage(
                client = get(qualifier = named<KtorResultsPage>()),
                dispatchers = get()
            )::at
        )
    }
}
