package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A section's update cleans its pages of the site's repeated text as the clip did, or leaves its notes alone. */
class UpdateSectionCleaningTest {
    private val engine = FakeLlmEngine().apply {
        readiness = Outcome.Failure(LlmError.NoModel)
    }
    private val contents = FakeNoteContentStore()
    private val scanner = FakeNoteScanner()

    // Datadog's page is offline; every page ends with the site's footer, which the clip took out.
    private val articles = mapOf(
        "https://x.com/docs" to "Intro to the docs.",
        "https://x.com/docs/axiom" to "Send traces to Axiom."
    )

    private val fetcher = PageFetcher { url ->
        if (url in articles) {
            Outcome.Success(FetchedPage(url, LINKS))
        } else {
            Outcome.Failure(PageProblem.OFFLINE)
        }
    }

    private val update = UpdateWebSourcesUseCase(
        WebSourceNotes(
            ClipWebPageUseCase(
                fetcher,
                { page ->
                    Outcome.Success(
                        Article(
                            page.url.substringAfterLast('/'),
                            listOf(articles.getValue(page.url), FOOTER)
                        )
                    )
                },
                engine,
                SupportCheck(engine)
            ),
            findSectionWith(fetcher),
            scanner,
            contents,
            FakeNoteFileOperations()
        )
    )

    private fun note(path: String, source: String, original: String) {
        val text = "---\nsource: \"$source\"\nclipped: 2026-10-01\n---\n\n# Title\n\n" +
            "## Original text\n\n$original\n"

        contents.texts[RelativePath(path)] = text
        scanner.addNote(NoteFile(RelativePath(path), null, null))
    }

    // The code review of 2026-12-11: with one page offline, the two read were compared uncleaned, and both notes
    // were rewritten with the site's footer the clip had taken out.
    @Test
    fun `a section with too few pages read to clean them is left as it is, to be tried again`() = runTest {
        listOf("Docs", "Docs/Axiom", "Docs/Datadog").forEach { name ->
            val source = "https://x.com/" + name.lowercase()
            val original = articles[source] ?: "To Datadog."
            note("Web sources/$name.md", source, original)
        }

        val before = contents.texts.toMap()

        val done = update(
            "/vault",
            RelativePath("Web sources"),
            "2026-12-11"
        ).toList().last()

        assertEquals(
            listOf<Any?>(UpdateStep.Done(failed = 3), before),
            listOf(done, contents.texts.toMap())
        )
    }

    private companion object {
        const val FOOTER = "Example Inc. All rights reserved, with every page of the site."
        const val LINKS = "<a href=/docs/axiom>Axiom</a> <a href=/docs/datadog>Datadog</a>"
    }
}
