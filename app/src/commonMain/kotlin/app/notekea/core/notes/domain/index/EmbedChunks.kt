package app.notekea.core.notes.domain.index

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.TextEmbedder

/*
 * How a note's chunks reach the embedding model, for the search index and for Related alike: each with the note's
 * title and headings in front, which give it its subject. The chunks fit the model by the estimate; the words in
 * front get what room is left, since a chunk's text matters more. What the model still refuses is a chunk it counts
 * longer than the estimate: that chunk is left out, and the rest of its note still found.
 */

private const val HEADING_JOIN = " › "

/** Skips chunks too long to embed; [EmbeddingError.TextTooLong] when none can be read. */
suspend fun embedChunks(
    textEmbedder: TextEmbedder,
    title: String,
    chunks: List<NoteChunk>
): Outcome<List<Pair<NoteChunk, FloatArray>>, EmbeddingError> {
    var tooLong: EmbeddingError? = null

    val kept = chunks.mapNotNull { chunk ->
        val text = embeddingText(title, chunk, textEmbedder.maxTokens)

        when (val embedded = textEmbedder.embed(listOf(text))) {
            is Outcome.Success -> {
                chunk to embedded.value.single()
            }

            is Outcome.Failure -> {
                if (embedded.error !is EmbeddingError.TextTooLong) return embedded
                tooLong = embedded.error
                null
            }
        }
    }

    val refusal = tooLong?.takeIf { kept.isEmpty() } ?: return Outcome.Success(kept)
    return Outcome.Failure(refusal)
}

/** [chunk] after its [title] and headings, cut to fit [maxTokens]: a character is at most a token. */
private fun embeddingText(title: String, chunk: NoteChunk, maxTokens: Int): String {
    val heading = (listOf(title) + chunk.headingPath).joinToString(HEADING_JOIN)
    val room = maxTokens - chunk.tokens - 1

    val shown = if (TokenEstimate.of(text = heading) <= room) {
        heading
    } else {
        heading.take((room - 1).coerceAtLeast(0))
    }

    return shown + StringPatterns.NEW_LINE + chunk.text
}
