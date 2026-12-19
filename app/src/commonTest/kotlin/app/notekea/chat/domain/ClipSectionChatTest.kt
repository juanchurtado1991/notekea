package app.notekea.chat.domain

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.PageProblem
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A page pasted in the chat to clip (the developer's request of 2026-11-11): when it links pages under its path and the
 * request says neither "only" nor "with its links", the chat asks; each answer clips what it says.
 */
class ClipSectionChatTest {
    private val depths = mutableListOf<Int>()
    private var progressShown: () -> Unit = {}

    private val clipper = object : WebPageClipper {
        override suspend fun clip(url: String) = Outcome.Success(value = draft(name = "Overview"))

        override suspend fun sectionOf(url: String, language: String?) = Outcome.Success(
            value = SectionAsked(
                url = url,
                prefix = "https://x.com/docs/",
                count = 2,
                more = 0,
                isOtherSubjects = url == ARTICLE
            )
        )

        override suspend fun counted(
            url: String,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<SectionAsked, PageProblem> = sectionOf(url = url, language = null)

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
                PageProgress(done = 1, total = FOUND, url = "https://x.com/docs/axiom")
            )

            return clips()
        }

        private fun clips() = Outcome.Success(
            value = listOf(draft(name = "Overview"), draft(name = "Overview/Axiom"), draft(name = "Overview/Datadog"))
        )
    }

    private val engine = FakeLlmEngine().also {
        it.reply = { SAID_NOTHING }
    }

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(
            contentStore = FakeNoteContentStore()
        ),
        notesReader = GhostTextNotesReader(),
        clipper = clipper
    )

    private suspend fun clipped(request: String, url: String = URL) = compose(
        step = ActionStep(kind = ActionKind.CLIP_URL, url = url),
        request = request,
        vaultPath = "/vault",
        notes = emptyList()
    )

    @Test
    fun `a page with links under its path is asked about, and each answer clips what it says`() =
        runTest {
            val asked = clipped(request = "clip $URL") as Outcome.Failure
            val only = clipped(request = "clip only $URL") as Outcome.Success
            val whole = clipped(request = "clip $URL with its linked pages") as Outcome.Success
            engine.reply = { """{"pages":"linked","every":false,"levels":0,"site":false}""" }
            val spanish = clipped(request = "recorta $URL con sus enlaces") as Outcome.Success

            assertEquals(
                expected = listOf<Any?>(
                    ActionProblem.SectionAsked(
                        SectionAsked(url = URL, prefix = "https://x.com/docs/", count = 2, more = 0)
                    ),
                    1,
                    3,
                    3
                ),
                actual = listOf(
                    asked.error,
                    only.value.content.size,
                    whole.value.content.size,
                    spanish.value.content.size
                )
            )
        }

    // The developer's decision of 2026-12-02: an encyclopedia's article links other subjects, not its section.
    @Test
    fun `a page whose links are the site's other subjects is clipped alone, never asked about`() =
        runTest {
            val clip = clipped(request = "clip $ARTICLE", url = ARTICLE) as Outcome.Success
            assertEquals(expected = 1, actual = clip.value.content.size)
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
            expected = listOf(1, 3),
            actual = listOf(alone, linked).map { it.value.content.size }
        )
    }

    private fun draft(name: String) = NoteDraft(
        path = RelativePath(value = "Web sources/$name.md"),
        text = name
    )

    // The developer's request of 2026-11-13: the Android docs gave only the pages their first page links.
    @Test
    fun `how deep the links are followed is said in levels, three at most, and told to the clipper`() =
        runTest {
            val progress = mutableListOf<PageProgress>()

            compose(
                step = ActionStep(kind = ActionKind.CLIP_URL, url = URL),
                request = "clip $URL with its linked pages, 2 levels deep",
                vaultPath = "/vault",
                notes = emptyList(),
                onProgress = { progress += it }
            )

            engine.reply = { """{"pages":"unsaid","every":false,"levels":3,"site":false}""" }
            clipped(request = "recorta $URL a 3 niveles")
            clipped(request = "clip $URL with its linked pages")
            engine.reply = { """{"pages":"linked","every":false,"levels":9,"site":false}""" }
            clipped(request = "clip $URL 9 levels deep")
            engine.reply = { """{"pages":"linked","every":true,"levels":0,"site":true}""" }
            clipped(request = "recorta toda la documentación de $URL")

            assertEquals(
                expected = listOf<Any?>(listOf(2, 3, 1, 3, 8), FOUND, 1 to FOUND),
                actual = listOf(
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
