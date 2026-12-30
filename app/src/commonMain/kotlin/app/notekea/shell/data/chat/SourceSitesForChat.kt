package app.notekea.shell.data.chat

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.web.domain.PageBrowser
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.sources.ClippedPage
import app.notekea.feature.chat.domain.sources.SourcePage
import app.notekea.feature.chat.domain.sources.SourceSites
import app.notekea.feature.chat.domain.writing.PageProgress
import app.notekea.feature.clips.domain.section.FoundSourcePage
import app.notekea.feature.clips.domain.section.WebSourceSearch
import kotlin.time.Clock
import kotlinx.coroutines.withContext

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
    ): Outcome<List<SourcePage>, PageProblem> = reading {
        search
            .pages(
                vaultPath = vaultPath,
                question = question,
                onFound = { onProgress(PageProgress(found = it)) }
            ).map { pages -> pages.map { SourcePage(it.url, it.about, it.section.value) } }
    }

    override suspend fun clip(
        vaultPath: String,
        pages: List<SourcePage>,
        onProgress: suspend (PageProgress) -> Unit
    ): List<ClippedPage> {
        var done = 0

        suspend fun told(url: String) {
            onProgress(PageProgress(done, pages.size, url))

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

    private suspend fun <T> reading(block: suspend () -> T): T = withContext(dispatchers.default) {
        pageBrowser.kept(block)
    }
}
