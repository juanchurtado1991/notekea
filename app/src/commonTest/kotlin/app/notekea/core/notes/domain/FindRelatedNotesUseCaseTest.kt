package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.RelatedNotes
import app.notekea.search.domain.FakeIndexStateStore
import app.notekea.search.domain.IndexVaultUseCase
import app.notekea.search.domain.PlanIndexUseCase
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The open note's related notes: closest in meaning first, never itself nor a note it links, at
 * most eight, each with the passage that matched; the notes it links apart.
 */
class FindRelatedNotesUseCaseTest {
    private val contents = FakeNoteContentStore()
    private val embedder = FakeTextEmbedder()
    private val index = FakeVectorIndex()
    private val chunkNote = ChunkNoteUseCase(NoteSections(OutlineFinder()))
    private val findRelated = FindRelatedNotesUseCase(
        chunkNote,
        embedder,
        index,
        contents,
        JetBrainsMarkdownLinkFinder()
    )

    @Test
    fun `the closest notes come first, without the open note nor those it links, each with its passage`() = runTest {
        indexed(
            SOUP to
                "Ripe tomatoes roasted with garlic and basil. Summer tomatoes from the beds.",
            GARDEN to "Tomatoes and basil grow in the beds by the fence.",
            BUDGET to "Quartz counters cost money; the kitchen waits.",
            MENU to "Monday arepas, Tuesday tomato soup."
        )

        val text = "# Garden\nTomatoes and basil in the beds. See [[Weekly menu]]."

        val result = (
            findRelated(
                vaultPath = VAULT,
                note = GARDEN,
                text = text,
                notes = ALL
            ) as Outcome.Success
        ).value

        assertEquals(listOf(MENU), result.linked)

        assertEquals(
            SOUP,
            result.related.first().path
        )

        assertEquals(
            false,
            result.related.any {
                it.path == GARDEN || it.path == MENU
            }
        )

        assertEquals(
            true,
            "tomatoes" in result.related
                .first()
                .snippet.text
                .lowercase()
        )
    }

    // Audit: the note a click opens was missing from "Already linked" when another note shared its name.
    @Test
    fun `a link to a name two notes share counts as linking the note a click opens`() = runTest {
        val root = RelativePath("Arepas.md")
        val shared = RelativePath("Recipes/Arepas.md")

        val result = findRelated(
            VAULT,
            GARDEN,
            "See [[Arepas]].",
            ALL + root + shared
        )

        assertEquals(
            listOf(root),
            (result as Outcome.Success).value.linked
        )
    }

    // Audit: a note the model could not read showed as the search model failing to load.
    @Test
    fun `a note too long for the model is told apart from a failing model, its links still shown`() = runTest {
        embedder.failure = EmbeddingError.TextTooLong(0, 600)

        val result = findRelated(
            VAULT,
            GARDEN,
            "See [[Weekly menu]].",
            ALL
        )

        assertEquals(
            Outcome.Success(
                RelatedNotes(
                    emptyList(),
                    listOf(MENU),
                    true
                )
            ),
            result
        )
    }

    @Test
    fun `at most eight notes are related`() = runTest {
        indexed(
            *(1..12)
                .map {
                    RelativePath(value = "Note $it.md") to "Tomatoes and basil, note $it."
                }.toTypedArray()
        )

        val result = findRelated(
            VAULT,
            GARDEN,
            "Tomatoes and basil.",
            ALL
        )

        assertEquals(
            FindRelatedNotesUseCase.LIMIT,
            (result as Outcome.Success).value.related.size
        )
    }

    @Test
    fun `a failing model is told, rather than no related notes`() = runTest {
        indexed(SOUP to "Tomatoes.")
        embedder.failure = EmbeddingError.EngineFailed

        val model = findRelated(VAULT, GARDEN, "Tomatoes.", ALL)

        assertEquals(
            Outcome.Failure(IndexRunError.Model),
            model
        )
    }

    // The developer's smoke of 2026-12-18: Related quoted "#flashcards", "::" and the cards' comments.
    @Test
    fun `a deck's passage reads as its questions and answers, without its tag, marks or comments`() = runTest {
        indexed(
            SOUP to "#flashcards\nWhat ripens in July?::Tomatoes <!--source: They ripen.-->"
        )

        val found = findRelated(VAULT, GARDEN, "Tomatoes.", ALL)

        assertEquals(
            listOf("What ripens in July? Tomatoes"),
            (found as Outcome.Success).value.related.map { it.snippet.text }
        )
    }

    /** Writes the notes and indexes them as the app does. */
    private suspend fun indexed(vararg notes: Pair<RelativePath, String>) {
        val files = notes.map { (path, text) ->
            contents.texts[path] = text

            NoteFile(
                path,
                text.length.toLong(),
                DATE
            )
        }

        IndexVaultUseCase(
            planIndex = PlanIndexUseCase(),
            chunkNote = chunkNote,
            noteContentStore = contents,
            textEmbedder = embedder,
            vectorIndex = index,
            indexStateStore = FakeIndexStateStore()
        )(VAULT, files).last()
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
        val DATE = Instant.parse("2026-11-03T10:00:00Z")
        val SOUP = RelativePath("Recipes/Tomato soup.md")
        val GARDEN = RelativePath("Projects/Garden.md")
        val BUDGET = RelativePath("Projects/Budget.md")
        val MENU = RelativePath("Recipes/Weekly menu.md")
        val ALL = listOf(SOUP, GARDEN, BUDGET, MENU)
    }
}
