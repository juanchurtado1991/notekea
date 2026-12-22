package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.notes.domain.index.embedChunks
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EmbedChunksTest {
    private val embedder = FakeTextEmbedder(maxTokens = 10)
    private val long = chunk(1, List(size = 20) { "word" }.joinToString(" "))

    // Every chunk the model refused threw away the vectors made before it.
    @Test
    fun `a chunk too long is left out, and each of the others is embedded once`() = runTest {
        val chunks = listOf(chunk(0, "Corn"), long, chunk(2, "Water"))

        val embedded = embedChunks(embedder, "Arepas", chunks) as Outcome.Success

        assertEquals(
            listOf(chunks[0], chunks[2]) to 2,
            embedded.value.map { it.first } to embedder.embedded.size
        )
    }

    @Test
    fun `a note whose every chunk is too long says so`() = runTest {
        val embedded = embedChunks(embedder, "Arepas", listOf(long, long)) as Outcome.Failure

        assertEquals(true, embedded.error is EmbeddingError.TextTooLong)
    }

    private fun chunk(index: Int, text: String) = NoteChunk(
        RelativePath("Arepas.md"),
        index,
        emptyList(),
        text.indices,
        text,
        1
    )
}
