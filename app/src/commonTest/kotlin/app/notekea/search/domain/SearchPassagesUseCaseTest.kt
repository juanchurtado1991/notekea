package app.notekea.search.domain

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.NoteChunk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Hybrid search, over the real content search and fakes of the index and the model. */
class SearchPassagesUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()
    private val store = FakeNoteContentStore()
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val cache = NoteTextCache(
        store
    )
    private val search = SearchPassagesUseCase(
        embedder,
        index,
        cache,
        MarkdownLineStripper(),
        SearchNoteContentUseCase(
            cache,
            NaturalNameComparator(),
            MarkdownLineStripper(),
            FakeAppDispatchers(testDispatcher)
        )
    )

    @Test
    fun `a note counts once, with its best line, the heading above it and the searched words marked`() = runTest(
        testDispatcher
    ) {
        val body = "## Dough\nKnead well.\nMix the **corn** flour.\n\n## Serving\nServe warm."

        val notes = listOf(
            note(AREPAS, body)
        )

        indexed(
            AREPAS,
            body,
            heading = "Recipes",
            passage = "## Dough\nKnead well.\nMix the **corn** flour."
        )

        indexed(
            AREPAS,
            body,
            heading = "Serving",
            passage = "## Serving\nServe warm.",
            index = 1
        )

        val result = found(notes, "corn").single()

        assertEquals(
            listOf("Dough", "Mix the corn flour.", "corn"),
            listOf(
                result.heading,
                result.snippet,
                result.snippet.substring(result.ranges.single())
            )
        )

        assertEquals(
            "Mix the **corn** flour.",
            body.substring(result.range)
        )
    }

    @Test
    fun `a heading that repeats the note's name says nothing, and a long line is cut`() = runTest(
        testDispatcher
    ) {
        val line = "Corn " + "flour ".repeat(40)

        val notes = listOf(
            note(AREPAS, "# Arepas\n$line")
        )

        indexed(
            AREPAS,
            "# Arepas\n$line",
            "# Arepas\n$line",
            "Arepas"
        )

        val result = found(notes, "corn").single()

        assertEquals(
            null to true,
            result.heading to (result.snippet.length < line.length)
        )
    }

    @Test
    fun `a chunk with no searched word stays only if it is close in meaning`() = runTest(
        testDispatcher
    ) {
        val notes = listOf(
            note(AREPAS, "Corn flour."),
            note(SONG, "A slow guitar.")
        )

        indexed(AREPAS, "Corn flour.", "Corn flour.")

        indexed(SONG, "A slow guitar.", "A slow guitar.")

        val result = found(notes, "flour")

        assertEquals(
            listOf(AREPAS),
            result.map { it.note.file.path }
        )
    }

    @Test
    fun `a tag keeps the notes that have it, and alone it needs no index`() = runTest(
        testDispatcher
    ) {
        val notes = listOf(
            note(AREPAS, "Corn flour #recipe"),
            note(SONG, "Corn fields")
        )

        indexed(AREPAS, "Corn flour #recipe", "Corn flour #recipe")

        indexed(SONG, "Corn fields", "Corn fields")

        val tagged = found(notes, "corn #recipe")

        embedder.embedded.clear()

        val tagAlone = found(notes, "#recipe")

        assertEquals(
            listOf(listOf(AREPAS), emptyList(), emptyList<Any>()),
            listOf(tagged.map { it.note.file.path }, tagAlone, embedder.embedded)
        )
    }

    @Test
    fun `a chunk beyond the note's text, which changed after indexing, is left out`() = runTest(
        testDispatcher
    ) {
        indexed(
            AREPAS,
            "Corn flour and more words.",
            "Corn flour and more words."
        )

        store.texts[AREPAS] = "Corn"

        val result = found(listOf(entry(AREPAS.value)), "corn")

        assertEquals(emptyList(), result)
    }

    @Test
    fun `a common word alone keeps nothing that is not close in meaning`() = runTest(
        testDispatcher
    ) {
        val notes = listOf(
            note(SONG, "The slow guitar.")
        )

        indexed(SONG, "The slow guitar.", "The slow guitar.")

        assertEquals(
            emptyList(),
            found(notes, "the football park")
        )
    }

    @Test
    fun `a chunk with no text left is skipped, and the others still answer`() = runTest(
        testDispatcher
    ) {
        val body = "\n\n\nCorn flour."

        val notes = listOf(
            note(AREPAS, body),
            note(SONG, "Corn fields.")
        )

        val blank = NoteChunk(AREPAS, 0, emptyList(), 0..1, "corn", 1)
        val vector = (embedder.embed(texts = listOf("corn")) as Outcome.Success).value.single()
        index.put(VAULT, AREPAS, listOf(blank), listOf(vector))

        indexed(SONG, "Corn fields.", "Corn fields.")

        assertEquals(
            listOf(SONG),
            found(notes, "corn").map { it.note.file.path }
        )
    }

    @Test
    fun `the snippet starts at the sentence with the word, accents or not`() = runTest(
        testDispatcher
    ) {
        val body = "Empieza aquí. Una canción lenta. Y sigue."

        val notes = listOf(
            note(AREPAS, body)
        )

        indexed(AREPAS, body, body)

        assertEquals(
            "Una canción lenta. Y sigue.",
            found(notes, "canción").single().snippet
        )
    }

    // Bug hunt S3: a short word or a prefix chose no sentence, and a dot in "3.500" started one mid-number.
    @Test
    fun `the snippet starts at the sentence holding a short word or a prefix, whole`() = runTest(
        testDispatcher
    ) {
        val body = "Intro " + "filler ".repeat(25) +
            "ends. The budget is 3.500 euros for JP. Then more."

        val notes = listOf(
            note(AREPAS, body)
        )

        indexed(AREPAS, body, body)

        assertEquals(
            listOf("jp", "euro").map {
                "The budget is 3.500 euros for JP. Then more." to it
            },
            listOf("jp", "euro").map { query ->
                val result = found(notes, query).single()
                val marked = result.snippet.substring(result.ranges.single())
                result.snippet to marked.lowercase()
            }
        )
    }

    // Bug hunt S8: a comment line in a code block was taken for the heading above the result.
    @Test
    fun `a hash line inside a code block is no heading, also when the passage starts in the block`() = runTest(
        testDispatcher
    ) {
        val body = "## Setup\n```bash\n# install first\nrun corn\n```\n"

        val notes = listOf(
            note(AREPAS, body)
        )

        indexed(
            AREPAS,
            body,
            heading = "Setup",
            passage = "# install first\nrun corn\n```"
        )

        val result = found(notes, "corn").single()

        assertEquals(
            "Setup" to "run corn",
            result.heading to result.snippet
        )
    }

    @Test
    fun `a model or an index that cannot answer says which`() = runTest(testDispatcher) {
        val notes = listOf(
            note(AREPAS, "Corn")
        )

        embedder.failure = EmbeddingError.EngineFailed

        val outcome = search(VAULT, notes, "corn")

        assertEquals(
            Outcome.Failure(IndexRunError.Model),
            outcome
        )
    }

    private suspend fun found(
        notes: List<NoteEntry>,
        query: String
    ): List<PassageResult> = (search(VAULT, notes, query) as Outcome.Success).value

    private fun note(
        path: RelativePath,
        body: String
    ): NoteEntry = entry(path = path.value).also { store.texts[path] = body }

    private suspend fun indexed(
        path: RelativePath,
        body: String,
        passage: String,
        heading: String? = null,
        index: Int = 0
    ) {
        store.texts[path] = body
        val start = body.indexOf(passage)

        val chunk = NoteChunk(
            path,
            index,
            listOfNotNull(heading),
            start until start + passage.length,
            passage,
            8
        )

        val vector = (embedder.embed(texts = listOf(passage)) as Outcome.Success).value

        val held = this.index.notes[VAULT]
            ?.get(path)
            .orEmpty()

        val chunks = held + (chunk to vector.single())
        this.index.put(VAULT, path, chunks.map { it.first }, chunks.map { it.second })
    }

    private companion object {
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val SONG = RelativePath("Song.md")
    }
}
