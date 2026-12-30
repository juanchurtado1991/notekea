package app.notekea.feature.search.domain.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.index.IndexError
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.notes.domain.index.VectorIndex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest

class IndexVaultSkippedNotesTest : IndexVaultTestBase() {
    @Test
    fun `a note too large, unreadable or too long is skipped and named, the others indexed`() = runTest {
        val notes = write(AREPAS to "Corn.", LONG to List(size = 50) { "word" }.joinToString(" ")) +
            NoteFile(
                HUGE,
                IndexVaultUseCase.MAX_NOTE_BYTES + 1,
                DATE
            ) +
            NoteFile(LOCKED, 1, DATE)

        val shortModel = indexVault(FakeTextEmbedder(maxTokens = SHORT_LIMIT))

        val last = shortModel(VAULT, notes).last()

        assertEquals(
            listOf(
                SkippedNote(HUGE, SkipReason.TOO_LARGE),
                SkippedNote(LOCKED, SkipReason.UNREADABLE),
                SkippedNote(LONG, SkipReason.TOO_LONG)
            ),
            last.skipped
        )

        assertEquals(setOf(AREPAS), index.notes.getValue(VAULT).keys)
    }

    @Test
    fun `an unexpected failure on one note skips it, the others still indexed`() = runTest {
        val broken = object : VectorIndex by index {
            override suspend fun put(
                vaultPath: String,
                note: RelativePath,
                chunks: List<NoteChunk>,
                vectors: List<FloatArray>
            ): Outcome<Unit, IndexError> {
                check(note != DUNE)

                return index.put(
                    vaultPath,
                    note,
                    chunks,
                    vectors
                )
            }
        }

        val notes = write(AREPAS to "Corn.", DUNE to "Water.", LISBON to "River.")

        val last = indexVault(embedder = embedder, vectorIndex = broken)(VAULT, notes).last()

        assertEquals(
            listOf(DUNE to SkipReason.FAILED),
            last.skipped.map {
                it.path to it.reason
            }
        )

        assertEquals(true to setOf(AREPAS, LISBON), last.isFinished to index.notes.getValue(VAULT).keys)
    }

    @Test
    fun `a note grown too large or too long leaves the index, and is not read again until it changes`() = runTest {
        val shortModel = indexVault(shortEmbedder)
        val small = write(AREPAS to "Corn.", LONG to "Few words.")

        shortModel(VAULT, small).last()

        val grown = listOf(small[0].copy(size = IndexVaultUseCase.MAX_NOTE_BYTES + 1)) +
            write(LONG to List(size = 50) { "word" }.joinToString(" "), size = 2)

        val first = shortModel(VAULT, grown).last()

        shortEmbedder.embedded.clear()

        val next = shortModel(VAULT, grown).last()

        assertEquals(emptySet<RelativePath>(), index.notes.getValue(VAULT).keys)

        assertEquals(first.skipped, next.skipped)

        assertEquals(
            listOf(SkipReason.TOO_LONG, SkipReason.TOO_LARGE) to emptyList<String>(),
            next.skipped.map { it.reason } to shortEmbedder.embedded
        )
    }

    @Test
    fun `a note back to a size it can be indexed at goes in the index again`() = runTest {
        val notes = write(AREPAS to "Corn.").map {
            it.copy(
                size =
                    IndexVaultUseCase.MAX_NOTE_BYTES + 1
            )
        }

        indexVault(VAULT, notes).last()

        val last = indexVault(VAULT, write(AREPAS to "Corn.")).last()

        assertEquals(1 to emptyList<SkippedNote>(), last.indexed to last.skipped)

        assertEquals(setOf(AREPAS), index.notes.getValue(VAULT).keys)
    }

    @Test
    fun `a chunk the model refuses is left out, the rest of its note indexed`() = runTest {
        val longSection = List(size = 150) { "word" }.joinToString(" ")
        val notes = write(LONG to "# One\n$longSection\n\n# Two\nShort section.")

        val last = indexVault(embedder = FakeTextEmbedder(maxTokens = 100))(VAULT, notes).last()

        val held = index
            .notes
            .getValue(VAULT)
            .getValue(LONG)
            .map { (chunk, _) -> chunk.headingPath }

        assertEquals(1 to emptyList<SkippedNote>(), last.indexed to last.skipped)

        assertEquals(listOf(listOf("Two")), held)
    }

    @Test
    fun `a long title is cut to what the chunk leaves, so the note is still indexed`() = runTest {
        val title = RelativePath(List(size = 50) { "title" }.joinToString(separator = " ") + ".md")

        val notes = write(title to "Six short words in this note.")

        val last = indexVault(embedder = FakeTextEmbedder(maxTokens = 20))(VAULT, notes).last()

        assertEquals(1 to emptyList<SkippedNote>(), last.indexed to last.skipped)
    }
}
