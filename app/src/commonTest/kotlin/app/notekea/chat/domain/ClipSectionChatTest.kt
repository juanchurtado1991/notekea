package app.notekea.chat.domain

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ClipAsked
import app.notekea.chat.domain.writing.ClipRequest
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A page pasted in the chat to clip: when it links pages under its path and the request says neither "only" nor "with
 * its links", the chat asks; each answer clips what it says.
 */
class ClipSectionChatTest {
    private val depths = mutableListOf<Int>()
    private var progressShown: () -> Unit = {}

    private val clipper = object : WebPageClipper {
        override suspend fun clip(url: String) = Outcome.Success(draft("Overview"))

        override suspend fun sectionOf(url: String, language: String?) = Outcome.Success(
            SectionAsked(
                url,
                "https://x.com/docs/",
                2,
                0,
                isOtherSubjects = url == ARTICLE
            )
        )

        override suspend fun counted(
            url: String,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<SectionAsked, PageProblem> = sectionOf(url, null)

        override suspend fun clipSection(
            url: String,
            isEvery: Boolean,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<List<NoteDraft>, PageProblem> {
            depths += depth
            onProgress(PageProgress(found = FOUND))
            progressShown()

            onProgress(
                PageProgress(1, FOUND, "https://x.com/docs/axiom")
            )

            return clips()
        }

        private fun clips() = Outcome.Success(
            listOf(draft("Overview"), draft("Overview/Axiom"), draft("Overview/Datadog"))
        )
    }

    private val engine = FakeLlmEngine().also {
        it.reply = { SAID_NOTHING }
    }

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(
            FakeNoteContentStore()
        ),
        GhostTextNotesReader(),
        clipper
    )

    private suspend fun clipped(request: String, url: String = URL) = clipped(TurnTask(request), url)

    private suspend fun clipped(request: TurnTask, url: String = URL) = compose(
        ActionStep(ActionKind.CLIP_URL, url = url),
        request,
        "/vault",
        emptyList()
    )

    @Test
    fun `a page with links under its path is asked about, and each answer clips what it says`() = runTest {
        val asked = clipped(request = "clip $URL") as Outcome.Failure
        val only = clipped(ClipRequest.of(URL, ClipAsked(true))) as Outcome.Success
        val whole = clipped(ClipRequest.of(URL, ClipAsked(isSection = true))) as Outcome.Success
        engine.reply = { """{"pages":"linked","every":false,"levels":0,"site":false}""" }
        val spanish = clipped(request = "recorta $URL con sus enlaces") as Outcome.Success

        assertEquals(
            listOf<Any?>(
                ActionProblem.SectionAsked(
                    SectionAsked(URL, "https://x.com/docs/", 2, 0)
                ),
                1,
                3,
                3
            ),
            listOf(
                asked.error,
                only.value.content.size,
                whole.value.content.size,
                spanish.value.content.size
            )
        )
    }

    // The developer's decision of 2026-12-02: an encyclopedia's article links other subjects, not its section.
    @Test
    fun `a page whose links are the site's other subjects is clipped alone, never asked about`() = runTest {
        val clip = clipped(request = "clip $ARTICLE", url = ARTICLE) as Outcome.Success
        assertEquals(1, clip.value.content.size)
    }

    // The web exams of 2026-12-01: research stopped 30 times out of 400 on a question about a source's linked pages.
    @Test
    fun `a page among the sources of research is clipped alone, never asked about`() = runTest {
        val research = "Investiga la varroa con fuentes\n\n$URL\nhttps://y.org/varroa"
        val alone = clipped(request = research) as Outcome.Success
        engine.reply = { """{"pages":"linked","every":false,"levels":0,"site":false}""" }

        val both = "clip $URL and https://y.org/varroa with their links"
        val linked = clipped(request = both) as Outcome.Success

        assertEquals(
            listOf(1, 3),
            listOf(alone, linked).map { it.value.content.size }
        )
    }

    private fun draft(name: String) = NoteDraft(
        RelativePath("Web sources/$name.md"),
        name
    )

    // The developer's request of 2026-11-13: the Android docs gave only the pages their first page links.
    @Test
    fun `how deep the links are followed is said in levels, three at most, and told to the clipper`() = runTest {
        val progress = mutableListOf<PageProgress>()

        compose(
            ActionStep(ActionKind.CLIP_URL, url = URL),
            ClipRequest.of(URL, ClipAsked(isSection = true, depth = 2)),
            "/vault",
            emptyList(),
            onProgress = { progress += it }
        )

        engine.reply = { """{"pages":"unsaid","every":false,"levels":3,"site":false}""" }
        clipped("recorta $URL a 3 niveles")
        clipped(ClipRequest.of(URL, ClipAsked(isSection = true)))
        engine.reply = { """{"pages":"linked","every":false,"levels":9,"site":false}""" }
        clipped("clip $URL 9 levels deep")
        engine.reply = { """{"pages":"linked","every":true,"levels":0,"site":true}""" }
        clipped("recorta toda la documentación de $URL")

        assertEquals(
            listOf<Any?>(listOf(2, 3, 1, 3, 8), FOUND, 1 to FOUND),
            listOf(
                depths,
                progress.first().found,
                progress.last().done to progress.last().total
            )
        )
    }

    private companion object {
        const val SAID_NOTHING = """{"pages":"unsaid","every":false,"levels":0,"site":false}"""
        const val URL = "https://x.com/docs/overview"
        const val ARTICLE = "https://x.org/wiki/Arepa"
        const val FOUND = 12
    }
}
