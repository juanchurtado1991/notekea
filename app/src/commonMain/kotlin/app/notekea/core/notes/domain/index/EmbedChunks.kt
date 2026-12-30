package app.notekea.core.notes.domain.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.TextEmbedder

// Title and headings give each chunk its subject; a chunk the model still refuses is skipped.

private const val HEADING_JOIN = " › "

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
