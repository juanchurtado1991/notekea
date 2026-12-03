package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.plan.ReadPage
import app.notekea.chat.domain.tool.TurnWeb
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.SearchHit
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.index.embedChunks

/**
 * The pages a turn read, kept as passages in a temporary index and searched as the notes are (the developer's
 * strategy for the web, 2026-12-02): the model is given the parts of all of them closest to the task, in the pages'
 * own words and not a model's summary of them. The turn's passages are forgotten when it ends.
 */
class PagePassages(
    private val chunkNote: ChunkNoteUseCase,
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val llmEngine: LlmEngine
) {
    /** [page] cut into passages and kept among those of the turn ([web]); false when it could not be. */
    suspend fun keep(page: ReadPage, web: TurnWeb): Boolean {
        val path = RelativePath(value = "${web.id}/${web.indexed.size + 1}.md")
        val chunks = chunkNote(note = path, text = page.text)
        val embedded = embedChunks(textEmbedder = textEmbedder, title = "", chunks = chunks)
        val (kept, vectors) = embedded.valueOrNull()?.unzip() ?: return false
        val put = vectorIndex.put(vaultPath = PAGES, note = path, chunks = kept, vectors = vectors)
        if (put is Outcome.Failure) return false
        if (web.indexed.isEmpty()) web.onEnd { forget(web = web) }
        web.indexed[path] = page
        return true
    }

    /** The passages of the pages the turn read closest to [question], best first; none when none answers it. */
    suspend fun closest(question: String, web: TurnWeb): List<PagePassage> {
        val passages = foundFor(question = question, web = web)
        val texts = passages.map { it.text }
        val scores = llmEngine.rerank(query = question, texts = texts).valueOrNull().orEmpty()

        val ranked = passages
            .zip(other = scores)
            .sortedByDescending { it.second }

        // As the notes' passages are: when even the best is under the gate, the pages do not answer.
        val best = ranked.firstOrNull()?.second ?: Float.NEGATIVE_INFINITY
        val isAnswered = best >= PassageSearch.GATE

        return ranked
            .take(n = if (isAnswered) EXCERPTS else 0)
            .map { it.first }
    }

    // The passages the index finds for [question] among the turn's pages, by its words and its meaning together.
    private suspend fun foundFor(question: String, web: TurnWeb): List<PagePassage> {
        val asked = textEmbedder.embed(texts = listOf(question)).valueOrNull()
        val vector = asked?.singleOrNull()
        if (vector == null || web.indexed.isEmpty()) return emptyList()

        val hits = vectorIndex.search(
            vaultPath = PAGES,
            text = question,
            vector = vector,
            limit = CANDIDATES,
            only = web.indexed.keys.toSet()
        )

        return hits.valueOrNull().orEmpty().mapNotNull { hit ->
            val page = web.indexed[hit.note]
            passageOf(hit = hit, page = page)
        }
    }

    private suspend fun forget(web: TurnWeb) {
        web.indexed.keys.forEach { vectorIndex.remove(vaultPath = PAGES, note = it) }
        web.indexed.clear()
    }

    private fun passageOf(hit: SearchHit, page: ReadPage?): PagePassage? {
        val body = page?.let { NoteDocument.fromText(text = it.text).body } ?: return null
        if (hit.range.last >= body.length) return null
        val text = body.substring(range = hit.range)
        return PagePassage(address = page.address, text = text)
    }

    private companion object {
        // Where the index keeps the pages of every turn, apart from any vault's notes.
        const val PAGES = "notekea:pages"
        const val CANDIDATES = 20
        const val EXCERPTS = 5
    }
}
