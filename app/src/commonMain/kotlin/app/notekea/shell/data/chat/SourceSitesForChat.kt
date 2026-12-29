package app.notekea.shell.data.chat

import app.notekea.chat.domain.sources.ClippedPage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.clips.domain.FoundSourcePage
import app.notekea.clips.domain.WebSourceSearch
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageBrowser
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * The chat's [SourceSites]: the sites of the vault's web sources, searched and clipped. The window asks, and pages can
 * weigh megabytes: they are read on [AppDispatchers.default].
 */
class SourceSitesForChat(
    private val search: WebSourceSearch,
    private val noteContentStore: NoteContentStore,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val pageBrowser: PageBrowser,
    private val dispatchers: AppDispatchers
) : SourceSites {
    override suspend fun sitesOf(vaultPath: String): List<String> = search.sites(vaultPath)

    override suspend fun pagesFor(
        vaultPath: String,
        question: String,
        onProgress: suspend (PageProgress) -> Unit
    ): List<SourcePage> = reading {
        search
            .pages(
                vaultPath = vaultPath,
                question = question,
                onFound = { onProgress(PageProgress(found = it)) }
            ).map { SourcePage(it.url, it.about, it.section.value) }
    }

    override suspend fun clip(
        vaultPath: String,
        pages: List<SourcePage>,
        onProgress: suspend (PageProgress) -> Unit
    ): List<ClippedPage> {
        var done = 0

        suspend fun told(url: String) {
            onProgress(
                PageProgress(done, pages.size, url)
            )

            done++
        }

        val written = reading {
            search.add(
                vaultPath,
                pages.map {
                    FoundSourcePage(
                        it.url,
                        it.about,
                        RelativePath(it.section)
                    )
                },
                CalendarDate.today(localCalendar, clock).iso,
                { told(it) }
            )
        }

        return written.mapNotNull { path ->
            noteContentStore
                .read(vaultPath, path)
                ?.let { ClippedPage(path, it) }
        }
    }

    // One browser for every page [block] reads.
    private suspend fun <T> reading(block: suspend () -> T): T = withContext(dispatchers.default) {
        pageBrowser.kept(block)
    }
}
