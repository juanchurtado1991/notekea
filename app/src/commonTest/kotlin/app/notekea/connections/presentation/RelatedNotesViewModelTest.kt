package app.notekea.connections.presentation

import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.search.domain.FakeIndexStateStore
import app.notekea.search.domain.IndexVaultUseCase
import app.notekea.search.domain.PlanIndexUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The Related section: it follows the open note, searches once the person pauses typing and when
 * the index ends a run, and tells a failing model apart.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RelatedNotesViewModelTest : ViewModelTestBase() {
    private val contents = FakeNoteContentStore()
    private val embedder = FakeTextEmbedder()
    private val index = FakeVectorIndex()
    private val chunkNote = ChunkNoteUseCase(NoteSections(OutlineFinder()))

    private fun viewModel() = RelatedNotesViewModel(
        VAULT,
        FindRelatedNotesUseCase(
            chunkNote,
            embedder,
            index,
            contents,
            JetBrainsMarkdownLinkFinder()
        )
    )

    @Test
    fun `opening a note finds its related notes, and another note starts again`() = runTest(
        testDispatcher
    ) {
        indexed()
        val viewModel = viewModel()

        viewModel.onIntent(
            RelatedNotesIntent.OnNoteChange("Tomatoes and basil.", GARDEN)
        )

        advanceUntilIdle()

        val garden = viewModel.state.value.related
            .map { it.path }

        viewModel.onIntent(
            RelatedNotesIntent.OnNoteChange("Quartz counters.", KITCHEN)
        )

        val whileLoading = viewModel.state.value.let {
            it.isLoading to it.related
        }

        assertEquals(
            SOUP,
            garden.first()
        )

        assertEquals(
            true to emptyList(),
            whileLoading
        )
    }

    @Test
    fun `typing searches once the person pauses`() = runTest(testDispatcher) {
        indexed()
        val viewModel = viewModel()

        viewModel.onIntent(
            RelatedNotesIntent.OnNoteChange("Tomatoes", GARDEN)
        )

        advanceUntilIdle()
        val before = embedder.embedded.size

        listOf("Tomatoes a", "Tomatoes an", "Tomatoes and basil").forEach {
            viewModel.onIntent(
                RelatedNotesIntent.OnNoteChange(it, GARDEN)
            )

            advanceTimeBy(300)
        }

        advanceUntilIdle()

        assertEquals(
            1,
            embedder.embedded.size - before
        )
    }

    @Test
    fun `a search that fails unexpectedly says so instead of looking like nothing related`() = runTest(testDispatcher) {
        indexed()

        contents.onRead = { error("bug") }

        val viewModel = viewModel()

        viewModel.onIntent(
            RelatedNotesIntent.OnNoteChange("Tomatoes.", GARDEN)
        )

        advanceUntilIdle()

        assertEquals(IndexRunError.Index, viewModel.state.value.error)
    }

    @Test
    fun `the end of an indexing run searches again, and a failing model is told`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel()

        viewModel.onIntent(
            RelatedNotesIntent.OnNoteChange("Tomatoes.", GARDEN)
        )

        advanceUntilIdle()

        val beforeIndex = viewModel.state.value.let {
            it.isIndexReady to it.related
        }

        indexed()
        viewModel.onIntent(RelatedNotesIntent.OnIndexChange(true))
        advanceUntilIdle()

        val afterIndex = viewModel.state.value.related
            .isNotEmpty()

        embedder.failure = EmbeddingError.EngineFailed
        viewModel.onIntent(RelatedNotesIntent.OnIndexChange(true))
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(false to emptyList<Any>(), true, IndexRunError.Model),
            listOf(beforeIndex, afterIndex, viewModel.state.value.error)
        )
    }

    @Test
    fun `already linked opens and folds`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(RelatedNotesIntent.OnLinkedToggle)
        assertEquals(true, viewModel.state.value.isLinkedOpen)
    }

    private suspend fun indexed() {
        val notes = listOf(
            SOUP to "Ripe tomatoes roasted with basil.",
            KITCHEN to "Quartz counters and a sink.",
            GARDEN to "Tomatoes and basil grow in the beds."
        ).map { (path, text) ->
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
        )(VAULT, notes).last()
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
        val DATE = Instant.parse("2026-11-03T10:00:00Z")
        val SOUP = RelativePath("Recipes/Tomato soup.md")
        val KITCHEN = RelativePath("Projects/Kitchen.md")
        val GARDEN = RelativePath("Projects/Garden.md")
    }
}
