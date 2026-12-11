package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A section's update cleans its pages of the site's repeated text as the clip did, or leaves its notes alone. */
class UpdateSectionCleaningTest {
    private val engine = FakeLlmEngine().apply {
        readiness = Outcome.Failure(error = LlmError.NoModel)
    }
    private val contents = FakeNoteContentStore()
    private val files = FakeAttachmentStore()

    // Datadog's page is offline; every page ends with the site's footer, which the clip took out.
    private val articles = mapOf(
        "https://x.com/docs" to "Intro to the docs.",
        "https://x.com/docs/axiom" to "Send traces to Axiom."
    )

    private val fetcher = PageFetcher { url ->
        if (url in articles) {
            Outcome.Success(value = FetchedPage(url = url, html = LINKS))
        } else {
            Outcome.Failure(error = ClipError.Offline)
        }
    }

    private val update = UpdateWebSourcesUseCase(
        clipWebPage = ClipWebPageUseCase(
            fetcher = fetcher,
            extractor = { page ->
                Outcome.Success(
                    value = Article(
                        title = page.url.substringAfterLast(delimiter = '/'),
                        paragraphs = listOf(articles.getValue(page.url), FOOTER)
                    )
                )
            },
            llmEngine = engine,
            supportCheck = SupportCheck(llmEngine = engine)
        ),
        findSection = FindSectionUseCase(fetcher = fetcher),
        attachmentStore = files,
        noteContentStore = contents,
        noteFileOperations = FakeNoteFileOperations()
    )

    private fun note(path: String, source: String, original: String) {
        val text = "---\nsource: \"$source\"\nclipped: 2026-10-01\n---\n\n# Title\n\n" +
            "## Original text\n\n$original\n"

        contents.texts[RelativePath(value = path)] = text
        files.contents[RelativePath(value = path)] = byteArrayOf()
    }

    // The code review of 2026-12-11: with one page offline, the two read were compared uncleaned, and both notes
    // were rewritten with the site's footer the clip had taken out.
    @Test
    fun `a section with too few pages read to clean them is left as it is, to be tried again`() =
        runTest {
            listOf("Docs", "Docs/Axiom", "Docs/Datadog").forEach { name ->
                val source = "https://x.com/" + name.lowercase()
                val original = articles[source] ?: "To Datadog."
                note(path = "Web sources/$name.md", source = source, original = original)
            }

            val before = contents.texts.toMap()

            val done = update(
                vaultPath = "/vault",
                target = RelativePath(value = "Web sources"),
                today = "2026-12-11"
            ).toList().last()

            assertEquals(
                expected = listOf<Any?>(UpdateStep.Done(failed = 3), before),
                actual = listOf(done, contents.texts.toMap())
            )
        }

    private companion object {
        const val FOOTER = "Example Inc. All rights reserved, with every page of the site."
        const val LINKS = "<a href=/docs/axiom>Axiom</a> <a href=/docs/datadog>Datadog</a>"
    }
}
