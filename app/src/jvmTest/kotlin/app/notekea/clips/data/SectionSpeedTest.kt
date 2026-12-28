package app.notekea.clips.data

import app.notekea.clips.data.browser.BrowserLauncher
import app.notekea.clips.data.browser.DevTools
import app.notekea.clips.data.browser.RealBrowser
import app.notekea.clips.domain.PageFetcher
import app.notekea.clips.domain.SectionLinks
import app.notekea.clips.domain.findSectionWith
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.fail
import kotlin.time.measureTimedValue

/** Not to be merged: how long a large documentation takes by the old way and by the browser. */
class SectionSpeedTest {
    @Test
    fun `how long`() = runBlocking<Unit> {
        val dispatchers = JvmAppDispatchers()
        val devTools = DevTools.client()
        val old = KtorPageFetcher(KtorPageFetcher.client(), dispatchers)
        val profiles = Files.createTempDirectory("speed")
        val launcher = BrowserLauncher({ RealBrowser.orSkip() }, RealBrowser.system, profiles, devTools)
        val browser = ChromiumPageFetcher(launcher, dispatchers)
        val said = mutableListOf<String>()
        var pages = emptyList<String>()

        suspend fun counted(name: String, fetcher: PageFetcher) {
            val (found, time) = measureTimedValue { findSectionWith(told(fetcher))(DOCS) }
            val section = (found as? Outcome.Success)?.value
            if (pages.isEmpty()) pages = section?.let { it.urls + it.rest }.orEmpty().take(100)
            said += "$name counted ${section?.let(::sizeOf)} in $time"
        }

        suspend fun read(name: String, fetcher: PageFetcher) {
            val times = pages.map { url -> measureTimedValue { fetcher.fetch(url) } }
            val sorted = times.map { it.duration }.sorted()
            val whole = times.count { it.value is Outcome.Success }
            val total = sorted.sumOf { it.inWholeMilliseconds }
            said += "$name read $whole of ${pages.size} in $total ms, median ${sorted[sorted.size / 2]}, " +
                "slowest ${sorted.last()}"
        }

        counted("old", old)
        browser.kept { counted("browser", browser) }
        read("old", old)
        browser.kept { read("browser", browser) }
        browser.close()
        fail((said + steps).joinToString(" | ", "SPEED "))
    }

    private val steps = mutableListOf<String>()

    private fun told(fetcher: PageFetcher) = PageFetcher { url ->
        val (page, time) = measureTimedValue { fetcher.fetch(url) }
        val end = (page as? Outcome.Success)?.value?.let { "${it.url} ${it.html.length}" } ?: page.toString()
        steps += "$url > $end $time"
        page
    }

    private fun sizeOf(section: SectionLinks) = section.urls.size + section.rest.size

    private companion object {
        const val DOCS = "https://kotlinlang.org/docs/"
    }
}
