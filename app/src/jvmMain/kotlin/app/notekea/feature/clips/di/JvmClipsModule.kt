package app.notekea.feature.clips.di

import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.data.KtorFileDownloader
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.core.web.domain.PageBrowser
import app.notekea.core.web.domain.WebSearchProvider
import app.notekea.feature.clips.data.ChromiumPageFetcher
import app.notekea.feature.clips.data.DuckDuckGoSearch
import app.notekea.feature.clips.data.HtmlArticleExtractor
import app.notekea.feature.clips.data.KtorResultsPage
import app.notekea.feature.clips.data.browser.BrowserLauncher
import app.notekea.feature.clips.data.browser.ChromiumBuild
import app.notekea.feature.clips.data.browser.ChromiumInstaller
import app.notekea.feature.clips.data.browser.InstalledBrowsers
import app.notekea.feature.clips.domain.article.ArticleExtractor
import app.notekea.feature.clips.domain.article.PageFetcher
import java.nio.file.Path
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module
import org.koin.dsl.onClose

private const val BROWSER_FOLDER = "browser"
private const val PROFILES_FOLDER = "browser-profiles"

val jvmClipsModule = module {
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
                profiles = Path.of(conventions.appDataDirectory, PROFILES_FOLDER)
            ),
            dispatchers = get()
        )
    } onClose { it?.close() } binds arrayOf(PageFetcher::class, PageBrowser::class)

    single<ArticleExtractor> { HtmlArticleExtractor() }

    single<WebSearchProvider> {
        DuckDuckGoSearch(
            resultsAt = KtorResultsPage(client = get(qualifier = named<KtorResultsPage>()), dispatchers = get())::at
        )
    }
}
