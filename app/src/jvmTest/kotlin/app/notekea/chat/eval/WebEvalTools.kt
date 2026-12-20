package app.notekea.chat.eval

import app.notekea.clips.data.DuckDuckGoSearch
import app.notekea.clips.data.KtorPageFetcher
import app.notekea.clips.data.ReadabilityArticleExtractor
import app.notekea.clips.domain.ClipSectionUseCase
import app.notekea.clips.domain.ClipWebPageUseCase
import app.notekea.clips.domain.DescribeSectionUseCase
import app.notekea.clips.domain.FindSectionUseCase
import app.notekea.clips.domain.SectionRanker
import app.notekea.clips.domain.SupportCheck
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.shell.data.chat.ClipsForChat
import java.io.File
import kotlin.time.Clock

/**
 * The web as the evaluations see it: DuckDuckGo and the pages, downloaded once into `-PwebPages` and read back from
 * there (only from there with `-PwebReplay=true`), and the app's own reader and clipper over them, so a page clipped
 * in a proposal is clipped as the chat would. The [planted] pages, by address, are served before any other.
 */
internal class WebEvalTools(
    engine: LlmEngine,
    embedder: TextEmbedder,
    dispatchers: JvmAppDispatchers,
    planted: Map<String, String> = emptyMap()
) {
    private val pages = RecordedPageFetcher(
        real = KtorPageFetcher(
            client = KtorPageFetcher.client(),
            dispatchers = dispatchers
        ),
        folder = File(
            System
                .getProperty("notekea.web.pages")
                .orEmpty()
                .ifEmpty { "build/web-pages" }
        ),
        isReplayOnly = System.getProperty("notekea.web.replay") == "true",
        planted = planted
    )

    private val extractor = ReadabilityArticleExtractor()

    val search = DuckDuckGoSearch(fetcher = pages)

    val clips = ClipsForChat(
        clipWebPage = clipperOf(engine = engine),
        findSection = FindSectionUseCase(
            fetcher = pages,
            ranker = SectionRanker(textEmbedder = embedder)
        ),
        clipSection = ClipSectionUseCase(clipWebPage = clipperOf(engine = engine)),
        describeSection = DescribeSectionUseCase(llmEngine = engine),
        fetcher = pages,
        extractor = extractor,
        localCalendar = JvmLocalCalendar(),
        clock = Clock.System
    )

    private fun clipperOf(engine: LlmEngine) = ClipWebPageUseCase(
        fetcher = pages,
        extractor = extractor,
        llmEngine = engine,
        supportCheck = SupportCheck(llmEngine = engine)
    )
}
