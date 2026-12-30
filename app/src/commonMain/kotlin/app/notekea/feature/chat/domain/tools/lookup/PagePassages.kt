package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.SearchHit
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.index.embedChunks
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.tools.TurnWeb
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PagePassages(
    private val chunkNote: ChunkNoteUseCase,
    private val textEmbedder: TextEmbedder,
    private val vectorIndex: VectorIndex,
    private val llmEngine: LlmEngine
) {
    private val sweeping = Mutex()
    private val unswept = mutableListOf(PAGES)

    suspend fun keep(page: ReadPage, web: TurnWeb): Boolean {
        val path = RelativePath("${web.id}/${web.indexed.size + 1}.md")
        val chunks = chunkNote(path, page.text)
        val embedded = embedChunks(textEmbedder, "", chunks)
        val (kept, vectors) = embedded.valueOrNull()?.unzip() ?: return false
        sweep()

        // Registered before putting, so a turn stopped meanwhile still forgets the pages.
        if (web.indexed.isEmpty()) web.onEnd { forget(web) }
        web.indexed[path] = page
        val isKept = vectorIndex.put(PAGES, path, kept, vectors) is Outcome.Success
        if (!isKept) web.indexed.remove(path)
        return isKept
    }

    suspend fun further(question: String, web: TurnWeb): List<PagePassage> {
        val passages = foundFor(question, web)
        val texts = passages.map { it.text }
        val scores = llmEngine.rerank(question, texts).valueOrNull().orEmpty()
        val read = web.indexed.values.map { it.address }

        return passages
            .zip(other = scores)
            .filter { it.second >= PassageSearch.GATE }
            .sortedByDescending { it.second }
            .take(n = FURTHER)
            .map { it.first }
            .sortedBy { it.start }
            .sortedBy { read.indexOf(it.address) }
    }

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

    // Sweeps once per run, since a killed run forgot nothing.
    private suspend fun sweep() = sweeping.withLock {
        unswept.removeFirstOrNull()?.let { vectorIndex.clear(it) }
    }

    private suspend fun forget(web: TurnWeb) {
        web.indexed.keys.forEach { vectorIndex.remove(PAGES, it) }
        web.indexed.clear()
    }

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
        const val START = 3_000

        private const val PAGES = "notekea:pages"
        private const val CANDIDATES = 20
        private const val FURTHER = 3
    }
}
