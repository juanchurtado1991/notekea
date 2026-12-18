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
 * strategy for the web, 2026-12-02): besides the start of the page it fetches, the model is given the parts of all
 * of them closest to the task, in the pages' own words. Forgotten when the turn ends.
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

    /**
     * The start of [page] the model is given, its first [START] characters of words ([PageWords]), kept in [web] as
     * shown so that the passages found later lie past it.
     */
    fun startOf(page: ReadPage, web: TurnWeb): String {
        val reach = PageWords.reach(text = page.text, count = START)
        web.shown[page.address] = reach
        return PageWords.of(text = page.text.take(n = reach))
    }

    /**
     * The passages closest to [question] among what the model has not been given of the pages the turn read, in the
     * pages' order; none when none answers it. Of a page fetched, only what lies past its start ([startOf]) counts; a
     * page read beside it is all new.
     */
    suspend fun further(question: String, web: TurnWeb): List<PagePassage> {
        val passages = foundFor(question = question, web = web)
        val texts = passages.map { it.text }
        val scores = llmEngine.rerank(query = question, texts = texts).valueOrNull().orEmpty()
        val read = web.indexed.values.map { it.address }

        // As the notes' passages are: one the reranker scores under the gate does not answer the task.
        return passages
            .zip(other = scores)
            .filter { it.second >= PassageSearch.GATE }
            .sortedByDescending { it.second }
            .take(n = FURTHER)
            .map { it.first }
            .sortedBy { it.start }
            .sortedBy { read.indexOf(element = it.address) }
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
            passageOf(hit = hit, shown = web.shown, page = page)
        }
    }

    private suspend fun forget(web: TurnWeb) {
        web.indexed.keys.forEach { vectorIndex.remove(vaultPath = PAGES, note = it) }
        web.indexed.clear()
    }

    // The part of [page] that [hit] found; of a page whose start was [shown], from the end of that start on, and
    // null when it is all in it.
    private fun passageOf(hit: SearchHit, shown: Map<String, Int>, page: ReadPage?): PagePassage? {
        val body = page?.let { NoteDocument.fromText(text = it.text).body } ?: return null
        val from = maxOf(hit.range.first, shown[page.address] ?: 0)
        val isNew = from <= hit.range.last && hit.range.last < body.length
        if (!isNew) return null
        val text = body.substring(range = from..hit.range.last).trim()

        return PagePassage(
            address = page.address,
            headings = hit.headingPath,
            text = text,
            start = from
        )
    }

    companion object {
        /** The characters of a page's words always given to the model when the page is read. */
        const val START = 3_000

        // Where the index keeps the pages of every turn, apart from any vault's notes.
        private const val PAGES = "notekea:pages"
        private const val CANDIDATES = 20
        private const val FURTHER = 3
    }
}
