package app.notekea.chat.domain.answer

import app.notekea.chat.domain.ChatError
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.index.SearchHit
import app.notekea.core.notes.domain.index.VectorIndex

/**
 * The passages of the notes that answer a query: the index's closest passages
 * reranked, none when even the best scores below [GATE]. What the loop's search and its frame read.
 */
class PassageSearch(
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val noteTextCache: NoteTextCache,
    private val llmEngine: LlmEngine
) {
    /**
     * The passages the reranker scores best for [query] (none under [GATE]), numbered from 1. [isScoped] when [notes]
     * are a note's or a folder's: the index looks among them alone, as the whole vault's closest may be all elsewhere.
     */
    suspend fun excerpts(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        query: String,
        isScoped: Boolean = false
    ): Outcome<List<AnswerSource>, ChatError> {
        val only = if (isScoped) notes.mapTo(HashSet()) { it.file.path } else null

        val found = when (val passages = passagesFor(vaultPath, notes, query, only)) {
            is Outcome.Success -> passages.value
            is Outcome.Failure -> return passages
        }

        return if (found.isEmpty()) {
            Outcome.Success(emptyList())
        } else {
            best(query, found)
        }
    }

    /** The index's [CANDIDATES] closest passages to [question], with their text. */
    private suspend fun passagesFor(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        question: String,
        only: Set<RelativePath>?
    ): Outcome<List<AnswerSource>, ChatError> {
        val vector = textEmbedder.embed(listOf(question)).valueOrNull()?.single()
            ?: return Outcome.Failure(ChatError.Search)

        val hits = vectorIndex
            .search(
                vaultPath,
                question,
                vector,
                CANDIDATES,
                only
            ).valueOrNull()
            ?: return Outcome.Failure(ChatError.Search)

        val byPath = notes.associateBy { it.file.path }

        val texts = noteTextCache.textsOf(
            vaultPath,
            hits
                .mapNotNull {
                    byPath[it.note]
                }.distinct()
        )

        val passages = hits.mapNotNull { hit ->
            sourceOf(
                hit,
                texts[hit.note]?.body
            )
        }

        // The frontmatter is not in the index: the properties of the notes the question names, or the index found,
        // compete beside it.
        val properties = PropertyPassages.of(
            question,
            notes,
            hits.mapTo(HashSet()) { it.note }
        )

        return Outcome.Success(passages + properties)
    }

    private fun sourceOf(hit: SearchHit, body: String?): AnswerSource? {
        val isInBody = body != null && hit.range.last < body.length
        if (!isInBody) return null

        // A clipped page is cited from its own text, never from the notes a model wrote about it above: a citation
        // must hold what the source says, not a summary that may be wrong.
        val original = WebSourcesFolder.originalStartIn(body)
        val isSummary = original != null && hit.range.first < original
        if (isSummary) return null

        return AnswerSource(
            0,
            hit.note,
            hit.headingPath,
            hit.range,
            body.substring(hit.range)
        )
    }

    /** The [EXCERPTS] passages the reranker scores best, numbered from 1; none when even the best is under [GATE]. */
    private suspend fun best(
        question: String,
        passages: List<AnswerSource>
    ): Outcome<List<AnswerSource>, ChatError> {
        val scores = when (
            val reranked = llmEngine.rerank(question, passages.map { it.text })
        ) {
            is Outcome.Success -> {
                reranked.value
            }

            is Outcome.Failure -> {
                return Outcome.Failure(
                    ChatError.Model(reranked.error)
                )
            }
        }

        val ranked = passages
            .zip(other = scores)
            .sortedByDescending { it.second }

        val isAnswerable = (ranked.firstOrNull()?.second ?: Float.NEGATIVE_INFINITY) >= GATE

        val best = ranked
            .take(n = if (isAnswerable) EXCERPTS else 0)
            .mapIndexed { index, (source, _) -> source.copy(index + 1) }

        return Outcome.Success(best)
    }

    companion object {
        /** Under this best reranker score the notes do not answer the question. */
        const val GATE = -8f

        private const val CANDIDATES = 20
        private const val EXCERPTS = 5
    }
}
