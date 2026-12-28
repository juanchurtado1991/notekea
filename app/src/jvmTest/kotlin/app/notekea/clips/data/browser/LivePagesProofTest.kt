package app.notekea.clips.data.browser

import app.notekea.clips.data.ChromiumPageFetcher
import app.notekea.clips.data.HtmlArticleExtractor
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

class LivePagesProofTest {
    @Test
    fun `the pages as they are today`() = runBlocking {
        val out = Path.of("build/reports/tests/live-pages").createDirectories()
        val fetcher = ChromiumPageFetcher(
            BrowserLauncher({ RealBrowser.orSkip() }, RealBrowser.system, Files.createTempDirectory("p"), 20.seconds) {
                PageGuard()
            },
            JvmAppDispatchers()
        )
        val lines = mutableListOf<String>()
        val pages = checkNotNull(javaClass.getResource("/live-pages/pages.tsv")).readText().trim().lines()
        fetcher.kept {
            pages.map { it.split('\t') }.forEach { (id, address) ->
                val (fetched, took) = measureTimedValue { fetcher.fetch(address) }
                val said = when (fetched) {
                    is Outcome.Failure -> fetched.error.name
                    is Outcome.Success -> {
                        out.resolve("$id.html").writeText(fetched.value.html)
                        when (val read = HtmlArticleExtractor().extract(fetched.value)) {
                            is Outcome.Failure -> read.error.toString()
                            is Outcome.Success -> {
                                out.resolve("$id.txt").writeText(read.value.title + "\n\n" + read.value.text)
                                "READ"
                            }
                        }
                    }
                }
                lines += "$id\t$said\t${took.inWholeMilliseconds}"
                out.resolve("log.tsv").writeText(lines.joinToString("\n"))
            }
        }
        fetcher.close()
    }
}
