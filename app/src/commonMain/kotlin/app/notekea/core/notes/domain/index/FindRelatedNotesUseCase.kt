package app.notekea.core.notes.domain.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.cards.CardLine
import app.notekea.core.notes.domain.cards.StudyDeck
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.NoteDocument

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
            return Outcome.Success(RelatedNotes(emptyList(), linked))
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

        val words = PassageSnippet.wordsOf(text)

        val related = best.take(n = LIMIT).mapNotNull {
            relatedOf(vaultPath, it, words)
        }

        return Outcome.Success(RelatedNotes(related, linked))
    }

    private fun refused(
        error: EmbeddingError,
        linked: List<RelativePath>
    ): Outcome<RelatedNotes, IndexRunError> = if (error is EmbeddingError.TextTooLong) {
        Outcome.Success(RelatedNotes(emptyList(), linked))
    } else {
        Outcome.Failure(IndexRunError.Model)
    }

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

    private fun plainLine(line: String, isDeck: Boolean): String {
        val text = stripper.strip(line, emptyList()).text
        if (!isDeck) return text
        if (MarkdownSyntax.isOnlyTag(text, StudyDeck.TAG)) return ""
        val card = CardLine.of(text) ?: return text
        return "${card.question} ${card.answer}"
    }

    companion object {
        const val LIMIT = 8

        private const val CANDIDATES = 30
    }
}
