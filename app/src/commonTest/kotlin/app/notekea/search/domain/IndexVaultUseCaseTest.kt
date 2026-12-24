package app.notekea.search.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * Bringing a vault's search index up to date: every note the first time, then only what changed; gone notes leave, a
 * stopped run resumes with the notes left, and a failing model or a busy index stops the run.
 */
class IndexVaultUseCaseTest : IndexVaultTestBase() {
    @Test
    fun `the first run indexes every note, telling its progress after each one`() = runTest {
        val notes = write(AREPAS to "# Arepas\nCorn dough.", DUNE to "# Dune\nDesert and water.")

        val progress = indexVault(VAULT, notes).toList()

        assertEquals(
            listOf(0, 1, 2, 2) to IndexProgress(
                2,
                2,
                2,
                isFinished = true
            ),
            progress.map { it.done } to progress.last()
        )

        assertEquals(
            setOf(AREPAS, DUNE),
            index.notes.getValue(VAULT).keys
        )

        assertEquals(
            listOf("Dune › Dune\n# Dune\nDesert and water."),
            embedder.embedded.take(1)
        )
    }

    @Test
    fun `the next run indexes only the note whose text changed, and a touched note keeps its vectors`() = runTest {
        val first = write(AREPAS to "# Arepas\nCorn dough.", DUNE to "# Dune\nDesert and water.")

        indexVault(VAULT, first).last()

        index.puts.clear()

        val changed = write(AREPAS to "# Arepas\nCorn dough and salt.", size = 2) +
            touched(first.last())

        val last = indexVault(VAULT, changed).last()

        assertEquals(listOf(AREPAS), index.puts)

        assertEquals(
            IndexProgress(2, 2, 1, isFinished = true),
            last
        )
    }

    @Test
    fun `a note gone from the vault leaves the index and its state`() = runTest {
        indexVault(
            VAULT,
            write(AREPAS to "Corn.", DUNE to "Water.")
        ).last()

        indexVault(
            VAULT,
            write(DUNE to "Water.")
        ).last()

        assertEquals(
            setOf(DUNE) to setOf(DUNE),
            index.notes.getValue(VAULT).keys to states.states.getValue(VAULT).keys
        )
    }

    // A run stopped by closing Notekea goes on with the notes left, counted from those already indexed: from zero it
    // would look as if indexing started over.
    @Test
    fun `a run stopped after its first note goes on with the notes left, counted from those done`() = runTest {
        val notes = write(AREPAS to "Corn.", DUNE to "Water.", LISBON to "River.")

        indexVault(vaultPath = VAULT, notes = notes).first { it.done == 1 }

        index.puts.clear()

        val resumed = indexVault(VAULT, notes).toList()

        assertEquals(
            listOf(AREPAS, LISBON),
            index.puts
        )

        assertEquals(
            (1 to 3) to IndexProgress(
                3,
                3,
                2,
                isFinished = true
            ),
            (resumed.first().done to resumed.first().total) to resumed.last()
        )
    }

    @Test
    fun `a failing model or a busy index stops the run, and nothing is marked done`() = runTest {
        val notes = write(AREPAS to "Corn.")
        embedder.failure = EmbeddingError.EngineFailed

        val model = indexVault(VAULT, notes).last()

        embedder.failure = null
        index.isBusy = true

        val busy = indexVault(VAULT, notes).last()

        assertEquals(
            listOf(IndexRunError.Model, IndexRunError.Index) to emptyList(),
            listOf(model.error, busy.error) to states.read(VAULT)
        )
    }

    // The review of the word lists: the index read words another way, and every vault was embedded again for it.
    @Test
    fun `an index whose words were read another way is put again with the vectors it has`() = runTest {
        val notes = write(AREPAS to "Corn.", DUNE to "Water.")
        indexVault(VAULT, notes).last()

        val earlier = indexVault.version.substringBefore("/words-")
        states.read(VAULT).forEach { states.save(VAULT, it.copy(version = earlier)) }
        val vectors = index.notes.getValue(VAULT).mapValues { (_, chunks) -> chunks.map { it.second.toList() } }
        index.puts.clear()
        embedder.embedded.clear()

        val last = indexVault(VAULT, notes).last()

        assertEquals(
            listOf<Any>(2, listOf(DUNE, AREPAS), emptyList<String>(), vectors, setOf(indexVault.version)),
            listOf<Any>(
                last.indexed,
                index.puts,
                embedder.embedded,
                index.notes.getValue(VAULT).mapValues { (_, chunks) -> chunks.map { it.second.toList() } },
                states.read(VAULT).map { it.version }.toSet()
            )
        )
    }

    @Test
    fun `another model indexes every note again`() = runTest {
        val notes = write(AREPAS to "Corn.", DUNE to "Water.")

        indexVault(VAULT, notes).last()

        val last = indexVault(embedder = FakeTextEmbedder("another-model"))(
            VAULT,
            notes
        ).last()

        assertEquals(2, last.indexed)
    }
}
