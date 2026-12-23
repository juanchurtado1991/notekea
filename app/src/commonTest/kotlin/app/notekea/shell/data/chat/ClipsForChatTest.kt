package app.notekea.shell.data.chat

import app.notekea.clips.domain.ArticleChange
import app.notekea.clips.domain.ClipSectionUseCase
import app.notekea.clips.domain.ClipWebPageUseCase
import app.notekea.clips.domain.DescribeSectionUseCase
import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageFetcher
import app.notekea.clips.domain.SupportCheck
import app.notekea.clips.domain.WebSourceNote
import app.notekea.clips.domain.articleOf
import app.notekea.clips.domain.findSectionWith
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** What the chat clips is a web source as any other: an update of it never takes what the person wrote. */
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
