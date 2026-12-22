package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.NoteChunk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The passages a search finds, reranked, over fakes of the index, the embedding model and the reranker. */
class PassageSearchTest {
    private val store = FakeNoteContentStore()
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val engine = FakeLlmEngine()
    private val notes = mutableListOf<NoteEntry>()

    private val search = PassageSearch(
        embedder,
        index,
        NoteTextCache(store),
        engine
    )

    @Test
    fun `the best passages are found, reranked and numbered from 1`() = runTest {
        indexed(AREPAS, AREPAS_BODY)

        indexed(BEANS, BEANS_BODY)

        engine.scoreOf = { _, text ->
            if ("corn" in text) 4f else -2f
        }

        val found = excerpts("What goes in the arepa dough?")

        assertEquals(
            listOf(1 to AREPAS, 2 to BEANS),
            found.map {
                it.number to it.note
            }
        )
    }

    @Test
    fun `nothing close enough is no passage, and the model never writes`() = runTest {
        indexed(AREPAS, AREPAS_BODY)

        engine.scoreOf = { _, _ ->
            -9f
        }

        assertEquals(
            listOf<Any>(emptyList<AnswerSource>(), true),
            listOf(excerpts("When is the dentist?"), engine.generated.isEmpty())
        )
    }

    @Test
    fun `an empty vault finds nothing, and a model or an index that fails says which`() = runTest {
        val empty = passages("Anything?")

        indexed(AREPAS, AREPAS_BODY)

        engine.failure = LlmError.NoModel
        val noModel = passages("Flour?")
        embedder.failure = EmbeddingError.EngineFailed

        assertEquals(
            listOf(
                Outcome.Success(emptyList()),
                Outcome.Failure(ChatError.Model(LlmError.NoModel)),
                Outcome.Failure(ChatError.Search)
            ),
            listOf(empty, noModel, passages("Flour?"))
        )
    }

    private suspend fun passages(query: String): Outcome<List<AnswerSource>, ChatError> =
        search.excerpts(VAULT, notes, query)

    private suspend fun excerpts(query: String): List<AnswerSource> = (passages(query = query) as Outcome.Success).value

    // The developer's doubt of 2026-11-14: a citation of a clipped page could be of the summary a model wrote about
    // it, which may be wrong, and read as the page's own words.
    @Test
    fun `a clipped page is cited from its own text, never from the notes a model wrote about it`() = runTest {
        val clip = RelativePath("Web sources/Outage.md")
        val summary = "The outage lasted two hours.\n\n"
        val original = "## Original text\n\nThe outage lasted nine hours, the company said."
        val body = summary + original

        store.texts[clip] = body
        notes += entry(clip.value)

        val chunks = listOf(
            NoteChunk(clip, 0, emptyList(), summary.indices, summary, 8),
            NoteChunk(
                clip,
                1,
                listOf("Original text"),
                summary.length until body.length,
                original,
                8
            )
        )

        val vectors = (embedder.embed(texts = chunks.map { it.text }) as Outcome.Success).value
        index.put(VAULT, clip, chunks, vectors)
        engine.scoreOf = { _, _ -> 4f }

        val read = search.excerpts(
            VAULT,
            notes,
            "How long did the outage last?"
        )

        assertEquals(
            listOf(original),
            (read as Outcome.Success).value.map { it.text }
        )
    }

    private suspend fun indexed(path: RelativePath, body: String) {
        store.texts[path] = body
        notes += entry(path.value)

        val chunk = NoteChunk(
            path,
            0,
            emptyList(),
            body.indices,
            body,
            8
        )

        val vector = (embedder.embed(texts = listOf(body)) as Outcome.Success).value.single()
        index.put(VAULT, path, listOf(chunk), listOf(vector))
    }

    private companion object {
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val BEANS = RelativePath("Recipes/Black beans.md")
        const val AREPAS_BODY = "Mix corn flour with warm water and salt."
        const val BEANS_BODY = "Soak the beans overnight, then cook them with flour of plantain."
    }
}
