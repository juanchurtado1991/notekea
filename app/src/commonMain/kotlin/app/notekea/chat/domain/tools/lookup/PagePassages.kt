package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tools.TurnWeb
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.SearchHit
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.index.embedChunks
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The pages a turn read, kept as passages in a temporary index searched like the notes, so the model gets their parts
 * closest to the task; forgotten when the turn ends.
 */
class PagePassages(
    private val chunkNote: ChunkNoteUseCase,
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val llmEngine: LlmEngine
) {
    private val sweeping = Mutex()
    private val unswept = mutableListOf(PAGES)

    /** [page] cut into passages and kept among those of the turn ([web]); false when it could not be. */
    suspend fun keep(page: ReadPage, web: TurnWeb): Boolean {
        val path = RelativePath("${web.id}/${web.indexed.size + 1}.md")
        val chunks = chunkNote(path, page.text)
        val embedded = embedChunks(textEmbedder, "", chunks)
        val (kept, vectors) = embedded.valueOrNull()?.unzip() ?: return false
        sweep()

        // Known before it is put: a turn stopped meanwhile forgets it all the same.
        if (web.indexed.isEmpty()) web.onEnd { forget(web) }
        web.indexed[path] = page
        val isKept = vectorIndex.put(PAGES, path, kept, vectors) is Outcome.Success
        if (!isKept) web.indexed.remove(path)
        return isKept
    }

    /**
     * The passages closest to [question] among what the model has not been given of the turn's pages, in page order; a
     * fetched page's [START] is already given.
     */
    suspend fun further(question: String, web: TurnWeb): List<PagePassage> {
        val passages = foundFor(question, web)
        val texts = passages.map { it.text }
        val scores = llmEngine.rerank(question, texts).valueOrNull().orEmpty()
        val read = web.indexed.values.map { it.address }

        // As the notes' passages are: one the reranker scores under the gate does not answer the task.
        return passages
            .zip(other = scores)
            .filter { it.second >= PassageSearch.GATE }
            .sortedByDescending { it.second }
            .take(n = FURTHER)
            .map { it.first }
            .sortedBy { it.start }
            .sortedBy { read.indexOf(it.address) }
    }

    // The passages the index finds for [question] among the turn's pages, by its words and its meaning together.
    private suspend fun foundFor(question: String, web: TurnWeb): List<PagePassage> {
        val asked = textEmbedder.embed(listOf(question)).valueOrNull()
        val vector = asked?.singleOrNull()
        if (vector == null || web.indexed.isEmpty()) return emptyList()

        val hits = vectorIndex.search(
            PAGES,
            question,
            vector,
            CANDIDATES,
            web.indexed.keys.toSet()
        )

        return hits.valueOrNull().orEmpty().mapNotNull { hit ->
            val page = web.indexed[hit.note]
            passageOf(hit, web.shown, page)
        }
    }

    // Once a run: a run that was killed forgot nothing.
    private suspend fun sweep() = sweeping.withLock {
        unswept.removeFirstOrNull()?.let { vectorIndex.clear(it) }
    }

    private suspend fun forget(web: TurnWeb) {
        web.indexed.keys.forEach { vectorIndex.remove(PAGES, it) }
        web.indexed.clear()
    }

    // The part of [page] that [hit] found; of a page whose start was [shown], from the end of that start on, and
    // null when it is all in it.
    private fun passageOf(hit: SearchHit, shown: Set<String>, page: ReadPage?): PagePassage? {
        val body = page?.let { NoteDocument.fromText(it.text).body } ?: return null
        val from = if (page.address in shown) maxOf(hit.range.first, START) else hit.range.first
        val isNew = from <= hit.range.last && hit.range.last < body.length
        if (!isNew) return null
        val text = body.substring(from..hit.range.last).trim()

        return PagePassage(
            page.address,
            hit.headingPath,
            text,
            from
        )
    }

    companion object {
        /** A page's first characters, always given to the model when the page is read. */
        const val START = 3_000

        // Where the index keeps the pages of every turn, apart from any vault's notes.
        private const val PAGES = "notekea:pages"
        private const val CANDIDATES = 20
        private const val FURTHER = 3
    }
}
