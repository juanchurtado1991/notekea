package app.notekea.core.notes.domain.index

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.CardLine
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * The notes closest in meaning to the open note, from its [text] as the editor has it: each of its chunks is embedded
 * and its nearest chunks found ([VectorIndex.nearest]); a note scores its closest chunk, and the [LIMIT] best are kept,
 * each with the passage that matched ([PassageSnippet]). The notes it links already come apart.
 */
class FindRelatedNotesUseCase(
    private val chunkNote: ChunkNoteUseCase,
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val noteContentStore: NoteContentStore,
    private val linkFinder: LinkFinder
) {
    private val stripper = MarkdownLineStripper()

    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        text: String,
        notes: Collection<RelativePath>
    ): Outcome<RelatedNotes, IndexRunError> {
        val linked = linkedNotes(note, text, notes)

        val chunks = chunkNote(note, text)

        if (chunks.isEmpty()) {
            return Outcome.Success(
                RelatedNotes(emptyList(), linked)
            )
        }

        val title = note.nameWithoutExtension

        val vectors = when (
            val embedded = embedChunks(
                textEmbedder,
                title,
                chunks
            )
        ) {
            is Outcome.Success -> embedded.value.map { (_, vector) -> vector }
            is Outcome.Failure -> return refused(embedded.error, linked)
        }

        val best = closest(
            vaultPath,
            vectors,
            linked + note
        )
            ?: return Outcome.Failure(IndexRunError.Index)

        val words = WORD
            .findAll(input = text.lowercase())
            .map { it.value }
            .toSet()

        val related = best.take(n = LIMIT).mapNotNull {
            relatedOf(vaultPath, it, words)
        }

        return Outcome.Success(
            RelatedNotes(related, linked)
        )
    }

    /** What the model refusing the note means: a note too long to compare is no failing model. */
    private fun refused(
        error: EmbeddingError,
        linked: List<RelativePath>
    ): Outcome<RelatedNotes, IndexRunError> = if (error is EmbeddingError.TextTooLong) {
        Outcome.Success(
            RelatedNotes(emptyList(), linked, true)
        )
    } else {
        Outcome.Failure(IndexRunError.Model)
    }

    /** The closest chunk of each note but [leftOut], closest first; null when the index cannot be read. */
    private suspend fun closest(
        vaultPath: String,
        vectors: List<FloatArray>,
        leftOut: List<RelativePath>
    ): List<SearchHit>? {
        val best = HashMap<RelativePath, SearchHit>()

        vectors.forEach { vector ->
            val found = vectorIndex.nearest(
                vaultPath,
                vector,
                CANDIDATES
            )

            val hits = found.valueOrNull() ?: return null

            hits
                .filter {
                    it.note !in leftOut
                }.forEach { hit ->
                    if ((best[hit.note]?.score ?: Float.NEGATIVE_INFINITY) < hit.score) {
                        best[hit.note] = hit
                    }
                }
        }

        return best.values.sortedByDescending { it.score }
    }

    /** The notes [text]'s links lead to when clicked ([LinkResolver.closest]) among [notes], once each, in order. */
    private fun linkedNotes(
        note: RelativePath,
        text: String,
        notes: Collection<RelativePath>
    ): List<RelativePath> {
        val resolver = LinkResolver(notes)

        return linkFinder
            .find(markdown = text)
            .mapNotNull { resolver.closest(it, note) }
            .filter { it != note }
            .distinct()
    }

    /** [hit]'s note with the passage that matched, read from its body; null when it can no longer be read. */
    private suspend fun relatedOf(
        vaultPath: String,
        hit: SearchHit,
        words: Set<String>
    ): RelatedNote? {
        val stored = noteContentStore.read(vaultPath, hit.note) ?: return null

        val body = NoteDocument.fromText(stored).body
        if (hit.range.last >= body.length) return null

        val isDeck = StudyDeck.isTagged(stored)

        val snippet = PassageSnippet.of(
            body.substring(hit.range),
            words,
            plain = { plainLine(it, isDeck) }
        )

        return RelatedNote(hit.note, hit.score, snippet)
    }

    /** [line] as a reader sees it, without its Markdown marks; in a deck, nor its tag nor its cards' separator. */
    private fun plainLine(line: String, isDeck: Boolean): String {
        val text = stripper.strip(line, emptyList()).text
        if (!isDeck) return text
        if (MarkdownSyntax.isOnlyTag(text, StudyDeck.TAG)) return ""
        val card = CardLine.of(text) ?: return text
        return "${card.question} ${card.answer}"
    }

    companion object {
        /** How many related notes the panel shows. */
        const val LIMIT = 8

        // The nearest chunks of each of the open note's chunks: enough for eight notes after the linked ones go.
        private const val CANDIDATES = 30
        private val WORD = Regex("\\p{L}{3,}")
    }
}
