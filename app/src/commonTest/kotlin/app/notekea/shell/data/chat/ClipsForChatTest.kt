package app.notekea.shell.data.chat

import app.notekea.core.common.FakeClock
import app.notekea.core.common.Outcome
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.feature.clips.domain.article.ArticleChange
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.PageFetcher
import app.notekea.feature.clips.domain.article.articleOf
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.SupportCheck
import app.notekea.feature.clips.domain.section.findSectionWith
import app.notekea.feature.clips.domain.update.WebSourceNote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class ClipsForChatTest {
    @Test
    fun `the notes the chat clips say which article they keep, a page alone and a section`() = runTest {
        val fetcher = PageFetcher { url ->
            Outcome.Success(FetchedPage(url, "<a href=/docs/axiom>Axiom</a> <a href=/docs/datadog>Datadog</a>"))
        }

        val engine = FakeLlmEngine().apply { readiness = Outcome.Failure(LlmError.NoModel) }
        val clip = ClipWebPageUseCase(fetcher, { Outcome.Success(articleOf(it)) }, engine, SupportCheck(engine))

        val chat = ClipsForChat(
            clip,
            findSectionWith(fetcher),
            ClipSectionUseCase(clip),
            DescribeSectionUseCase(engine),
            fetcher,
            { Outcome.Success(articleOf(it)) },
            FakeLocalCalendar(),
            FakeClock(Instant.parse("2026-11-11T09:00:00Z"))
        )

        val alone = chat.clip("https://x.com/docs/intro").valueOrNull()
        val section = chat.clipSection("https://x.com/docs/intro", false, 1) {}.valueOrNull().orEmpty()
        val drafts = listOfNotNull(alone) + section

        assertEquals(
            List(4) { ArticleChange.NEW to ArticleChange.EDITED },
            drafts.map { draft ->
                WebSourceNote.changeOf(draft.text, CHANGED) to WebSourceNote.changeOf(draft.text + "Mine.\n", CHANGED)
            }
        )
    }

    private companion object {
        const val CHANGED = "A page that changed."
    }
}
