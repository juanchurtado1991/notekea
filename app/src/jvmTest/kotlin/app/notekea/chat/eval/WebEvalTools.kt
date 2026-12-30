package app.notekea.chat.eval

import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.clips.data.DuckDuckGoSearch
import app.notekea.feature.clips.data.HtmlArticleExtractor
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.FindSectionUseCase
import app.notekea.feature.clips.domain.section.SectionRanker
import app.notekea.feature.clips.domain.section.SupportCheck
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
        LivePages(dispatchers),
        File(
            System
                .getProperty("notekea.web.pages")
                .orEmpty()
                .ifEmpty { "build/web-pages" }
        ),
        System.getProperty("notekea.web.replay") == "true",
        planted
    )

    private val extractor = HtmlArticleExtractor()

    val search = DuckDuckGoSearch(RecordedResults(pages)::at)

    val clips = ClipsForChat(
        clipperOf(engine),
        FindSectionUseCase(
            pages,
            SectionRanker(embedder)
        ),
        ClipSectionUseCase(clipperOf(engine)),
        DescribeSectionUseCase(engine),
        pages,
        extractor,
        JvmLocalCalendar(),
        Clock.System
    )

    private fun clipperOf(engine: LlmEngine) = ClipWebPageUseCase(
        pages,
        extractor,
        engine,
        SupportCheck(engine)
    )
}
