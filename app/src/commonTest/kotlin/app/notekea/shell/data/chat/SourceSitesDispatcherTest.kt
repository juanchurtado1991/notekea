package app.notekea.shell.data.chat

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.FakeClock
import app.notekea.core.common.InlineDispatcher
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.web.domain.FakePageBrowser
import app.notekea.feature.chat.domain.sources.SourcePage
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.PageFetcher
import app.notekea.feature.clips.domain.article.articleOf
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.section.SupportCheck
import app.notekea.feature.clips.domain.section.WebSourceSearch
import app.notekea.feature.clips.domain.section.findSectionWith
import app.notekea.feature.clips.domain.update.WebSourceNotes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SourceSitesDispatcherTest {
    private val default = InlineDispatcher()

    private val dispatchers = object : AppDispatchers by FakeAppDispatchers(UnconfinedTestDispatcher()) {
        override val default = this@SourceSitesDispatcherTest.default
    }

    @Test
    fun `the sites' pages are looked for and clipped on the default dispatcher`() = runTest {
        val isOff = mutableListOf<Boolean>()

        val fetcher = PageFetcher { url ->
            isOff += default.isRunning
            Outcome.Success(FetchedPage(url, "<a href=/docs/axiom>Axiom</a>"))
        }

        val index = RelativePath("web sources/Docs.md")
        val store = FakeNoteContentStore()
        store.texts[index] = "---\nsource: \"https://x.com/docs\"\n---\n\n## Pages\n\n## Original text\n\nIntro.\n"
        val scanner = FakeNoteScanner()
        scanner.addNote(NoteFile(index, null, null))

        val find = findSectionWith(fetcher)
        val engine = FakeLlmEngine()
        val clip = ClipWebPageUseCase(fetcher, { Outcome.Success(articleOf(it)) }, engine, SupportCheck(engine))
        val notes = WebSourceNotes(clip, find, scanner, store, FakeNoteFileOperations())
        val byWords = FakeTextEmbedder().apply { failure = EmbeddingError.EngineFailed }

        val browser = FakePageBrowser()

        val sites = SourceSitesForChat(
            WebSourceSearch(notes, find, byWords),
            store,
            FakeLocalCalendar(),
            FakeClock(Instant.parse("2026-11-11T09:00:00Z")),
            browser,
            dispatchers
        )

        sites.pagesFor("/vault", "axiom traces") {}
        val looked = isOff.size
        sites.clip("/vault", listOf(SourcePage("https://x.com/docs/axiom", "Axiom", index.value))) {}

        assertEquals(listOf(true, true, true), listOf(looked > 0, isOff.size > looked, isOff.all { it }))
        assertEquals(2, browser.openings)
    }
}
