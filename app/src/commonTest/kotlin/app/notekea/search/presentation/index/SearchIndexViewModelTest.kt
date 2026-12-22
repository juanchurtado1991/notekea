package app.notekea.search.presentation.index

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.DescribeElapsedTimeUseCase
import app.notekea.core.domain.time.ElapsedTime
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.IndexError
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.search.domain.FakeIndexStateStore
import app.notekea.search.domain.IndexVaultUseCase
import app.notekea.search.domain.PlanIndexUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The vault's search index while it is open: a change of its notes starts one run a moment later,
 * a busy index is tried again, Rebuild index starts over, and a large first run shows its notice.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchIndexViewModelTest : ViewModelTestBase() {
    private val contents = FakeNoteContentStore()
    private val index = FakeVectorIndex()
    private val states = FakeIndexStateStore()
    private val clock = FakeClock(NOW)
    private val embedder = FakeTextEmbedder()

    private fun viewModel(vectorIndex: VectorIndex = index) = SearchIndexViewModel(
        VAULT,
        IndexVaultUseCase(
            PlanIndexUseCase(),
            ChunkNoteUseCase(
                NoteSections(OutlineFinder())
            ),
            contents,
            embedder,
            vectorIndex,
            states
        ),
        vectorIndex,
        states,
        DescribeElapsedTimeUseCase(clock),
        clock
    )

    @Test
    fun `a burst of changes once the tree is loaded starts one run, which ends with the notes ready`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel()
        val notes = write(2)

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(notes, false)
        )

        advanceUntilIdle()
        val beforeLoaded = index.puts.size

        repeat(3) {
            viewModel.onIntent(
                SearchIndexIntent.OnNotesChange(notes, true)
            )
        }

        advanceUntilIdle()

        assertEquals(
            0 to 2,
            beforeLoaded to index.puts.size
        )

        assertEquals(
            false to 2,
            viewModel.state.value.let {
                it.isRunning to it.readyNotes
            }
        )
    }

    @Test
    fun `an index another Notekea holds is tried again later`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel()
        index.isBusy = true

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(write(1), true)
        )

        advanceTimeBy(1_000)
        val whileBusy = index.puts.size
        index.isBusy = false
        advanceUntilIdle()

        assertEquals(
            0 to 1,
            whileBusy to index.puts.size
        )
    }

    @Test
    fun `Rebuild index forgets the index and reads every note again`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel()

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(write(2), true)
        )

        advanceUntilIdle()
        index.puts.clear()

        viewModel.onIntent(SearchIndexIntent.OnRebuildClick)
        advanceUntilIdle()

        assertEquals(2, index.puts.size)
    }

    // Audit: a change of the tree cancelled Rebuild between emptying the index and forgetting the state, which went on
    // saying every note was done: the index stayed empty.
    @Test
    fun `a change of the notes in the middle of Rebuild still leaves every note in the index`() = runTest(
        testDispatcher
    ) {
        val slowToClear = object : VectorIndex by index {
            override suspend fun clear(vaultPath: String): Outcome<Unit, IndexError> = index
                .clear(
                    vaultPath = vaultPath
                ).also { delay(100) }
        }

        val viewModel = viewModel(slowToClear)
        val notes = write(2)

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(notes, true)
        )

        advanceUntilIdle()

        viewModel.onIntent(SearchIndexIntent.OnRebuildClick)
        advanceTimeBy(50)

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(notes, true)
        )

        advanceUntilIdle()

        assertEquals(
            2,
            index.notes.getValue(VAULT).size
        )
    }

    @Test
    fun `a Rebuild that cannot empty the index stops there and says so`() = runTest(
        testDispatcher
    ) {
        val busyToClear = object : VectorIndex by index {
            override suspend fun clear(vaultPath: String): Outcome<Unit, IndexError> = Outcome.Failure(
                IndexError.Busy
            )
        }

        val viewModel = viewModel(busyToClear)

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(write(2), true)
        )

        advanceUntilIdle()
        index.puts.clear()

        viewModel.onIntent(SearchIndexIntent.OnRebuildClick)
        advanceUntilIdle()

        assertEquals(
            0 to IndexRunError.Index,
            index.puts.size to viewModel.state.value.error
        )
    }

    @Test
    fun `a change of the notes while Rebuild waits for the run before it does not lose the Rebuild`() = runTest(
        testDispatcher
    ) {
        val slowToPut = object : VectorIndex by index {
            override suspend fun put(
                vaultPath: String,
                note: RelativePath,
                chunks: List<NoteChunk>,
                vectors: List<FloatArray>
            ): Outcome<Unit, IndexError> = withContext(NonCancellable) {
                delay(100)

                index.put(
                    vaultPath,
                    note,
                    chunks,
                    vectors
                )
            }
        }

        val viewModel = viewModel(slowToPut)

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(write(2), true)
        )

        advanceUntilIdle()
        val notes = write(3)
        index.puts.clear()

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(notes, true)
        )

        advanceTimeBy(350)
        viewModel.onIntent(SearchIndexIntent.OnRebuildClick)
        advanceTimeBy(10)

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(notes, true)
        )

        advanceUntilIdle()

        assertEquals(
            notes.map { it.path }.toSet(),
            index.puts.toSet()
        )
    }

    @Test
    fun `a Rebuild whose state cannot be forgotten leaves the index as it was and says so`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel()

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(write(2), true)
        )

        advanceUntilIdle()
        states.isClearRefused = true

        viewModel.onIntent(SearchIndexIntent.OnRebuildClick)
        advanceUntilIdle()

        assertEquals(
            2 to IndexRunError.Index,
            index.notes.getValue(VAULT).size to viewModel.state.value.error
        )
    }

    @Test
    fun `a large first run shows its notice until dismissed, and the details tell when the last run was`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel()
        embedder.millisPerText = 10

        viewModel.onIntent(
            SearchIndexIntent.OnNotesChange(
                write(120),
                true
            )
        )

        advanceTimeBy(400)
        val showsNotice = viewModel.state.value.showsNotice
        viewModel.onIntent(SearchIndexIntent.OnNoticeDismiss)
        val afterDismiss = viewModel.state.value.showsNotice
        advanceUntilIdle()
        clock.currentTime = NOW + 5.minutes
        viewModel.onIntent(SearchIndexIntent.OnDetailsToggle)

        assertEquals(
            listOf<Any?>(true, false, ElapsedTime.Minutes(5)),
            listOf(showsNotice, afterDismiss, viewModel.state.value.lastRun)
        )
    }

    /** [count] notes written to the vault, as the tree reports them. */
    private fun write(count: Int): List<NoteFile> = (1..count).map { number ->
        val path = RelativePath("Note $number.md")
        contents.texts[path] = "# Note $number\nSome words of note $number."
        NoteFile(path, 1, NOW)
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
        val NOW = Instant.parse("2026-11-03T10:00:00Z")
    }
}
