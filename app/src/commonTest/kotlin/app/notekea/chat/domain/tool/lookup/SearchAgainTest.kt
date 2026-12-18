package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.NoteChunk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A search the turn already ran shows the passages it has not shown yet: held-out 11 (2026-12-17) searched "octubre"
 * four times, was shown the same four meetings each time, and the summary left out the fifth. A search in other words
 * is another question, shown its own best passages.
 */
class SearchAgainTest {
    private val store = FakeNoteContentStore()
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = store)

    private val meetings = (1..6).map { RelativePath(value = "Meetings/Meeting $it.md") }

    private val search = SearchTool(
        passageSearch = PassageSearch(
            textEmbedder = embedder,
            vectorIndex = index,
            noteTextCache = cache,
            llmEngine = engine
        ),
        noteTextCache = cache
    )

    @Test
    fun `the same search run again shows the meetings the first did not`() = runTest {
        meetings.forEach { indexed(path = it) }
        val context = contextOf(notes = meetings)

        val said = List(size = 2) { topicsIn(said = searched(context = context)) }

        assertEquals(
            expected = listOf(listOf(6, 5, 4, 3), listOf(2, 1)),
            actual = said
        )
    }

    @Test
    fun `a search whose every passage was shown shows them again`() = runTest {
        val few = meetings.take(n = 3)
        few.forEach { indexed(path = it) }
        val context = contextOf(notes = few)

        val said = List(size = 2) { topicsIn(said = searched(context = context)) }

        assertEquals(
            expected = listOf(listOf(3, 2, 1), listOf(3, 2, 1)),
            actual = said
        )
    }

    // Run qual2, housing-coop: after a first search, a date searched in its own words was shown only what the first
    // had not shown, and the 12B searched that date three times.
    @Test
    fun `a search in other words shows its best passages, shown before or not`() = runTest {
        meetings.forEach { indexed(path = it) }
        val context = contextOf(notes = meetings)

        val said = listOf("octubre", "reunion").map {
            topicsIn(said = searched(context = context, query = it))
        }

        assertEquals(
            expected = listOf(listOf(6, 5, 4, 3), listOf(6, 5, 4, 3)),
            actual = said
        )
    }

    private fun contextOf(notes: List<RelativePath>) = ToolContext(
        vaultPath = VAULT,
        notes = notes.map { entry(path = it.value) },
        task = "de que hablamos en las reuniones de octubre? resumen rapido",
        openNote = null
    )

    private suspend fun searched(
        context: ToolContext,
        query: String = "octubre"
    ): String = search.run(
        call = ToolCall(
            name = SearchTool.NAME,
            arguments = mapOf(SearchTool.QUERY to query)
        ),
        context = context
    ).forModel

    // The topic of each passage shown, in the order shown.
    private fun topicsIn(said: String): List<Int> = TOPIC
        .findAll(input = said)
        .map { it.groupValues[1].toInt() }
        .toList()

    // Each meeting's one passage; the reranker scores the later meetings higher.
    private suspend fun indexed(path: RelativePath) {
        val number = meetings.indexOf(element = path) + 1
        val body = "Reunion de octubre: tema $number."
        store.texts[path] = body

        val chunk = NoteChunk(path, 0, emptyList(), body.indices, body, tokens = 8)
        val vector = (embedder.embed(texts = listOf(body)) as Outcome.Success).value.single()
        index.put(VAULT, path, listOf(chunk), listOf(vector))

        engine.scoreOf = { _, text ->
            TOPIC
                .find(input = text)
                ?.groupValues
                ?.get(1)
                ?.toFloat()
                ?: 0f
        }
    }

    private companion object {
        val TOPIC = Regex(pattern = "tema (\\d)")
    }
}
