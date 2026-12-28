package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexError
import app.notekea.core.notes.domain.index.NoteChunk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.apache.lucene.analysis.es.SpanishAnalyzer
import org.apache.lucene.document.Document
import org.apache.lucene.document.Field
import org.apache.lucene.document.KnnFloatVectorField
import org.apache.lucene.document.StoredField
import org.apache.lucene.document.StringField
import org.apache.lucene.document.TextField
import org.apache.lucene.index.IndexWriter
import org.apache.lucene.index.IndexWriterConfig
import org.apache.lucene.index.VectorSimilarityFunction
import org.apache.lucene.store.FSDirectory
import java.nio.file.Files
import kotlin.io.path.listDirectoryEntries
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The search index on real files, with vectors made by hand: found by meaning and by words (accents
 * and a language's word endings aside), replaced, removed and cleared, kept on disk, one per vault.
 */
class LuceneVectorIndexTest {
    private val testDispatcher = StandardTestDispatcher()
    private val root = Files.createTempDirectory("notekea-index")

    private fun index() = LuceneVectorIndex(
        root.toString(),
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `a question finds the chunk closest in meaning, and by its words without accents or plurals`() = runTest(
        testDispatcher
    ) {
        val index = index()

        index.put(
            VAULT,
            AREPAS,
            listOf(
                chunk(AREPAS, "Masa de maíz")
            ),
            listOf(EAST)
        )

        index.put(
            VAULT,
            SONG,
            listOf(
                chunk(SONG, "Una canción y sus recetas")
            ),
            listOf(NORTH)
        )

        val byMeaning = notesFound(index, "", NORTH_EAST_ISH)

        val byWords = notesFound(index, "cancion receta", EAST)

        assertEquals(
            listOf(listOf(SONG, AREPAS), listOf(SONG, AREPAS)),
            listOf(byMeaning, byWords)
        )
    }

    // Every note was read as a Spanish one: "Haus" did not find "Häuser", nor "книга" "книги".
    @Test
    fun `a word is found in another of its forms in the language of its note, whatever the question's`() = runTest(
        testDispatcher
    ) {
        val index = index()
        val house = RelativePath("Haus.md")
        val books = RelativePath("Книги.md")

        listOf(
            house to "Die Häuser der Stadt und ihre Gärten",
            books to "Это мои книги, и они не на столе",
            SONG to "Una canción y sus recetas",
            AREPAS to "The planets are in the night sky"
        ).forEach { (note, text) -> index.put(VAULT, note, listOf(chunk(note, text)), listOf(EAST)) }

        val found = listOf("Haus", "книга", "receta", "planet", "plan").map { word ->
            val hits = (index.search(VAULT, word, EAST, 10, null) as Outcome.Success).value
            hits.filter { it.hasWords }.map { it.note }
        }

        assertEquals(
            listOf(listOf(house), listOf(books), listOf(SONG), listOf(AREPAS), emptyList()),
            found
        )
    }

    // The review of the word lists: each language had a field, and so its own weight for a word. "arepas", in all three
    // Spanish notes, was worth nothing there, and a passing mention in one of the many English notes came first.
    @Test
    fun `the notes about a word come before one that mentions it, however few are in their language`() = runTest(
        testDispatcher
    ) {
        val index = index()
        val mention = RelativePath("Trip.md")
        val spanish = (1..3).map { RelativePath("Recetas/Arepas $it.md") }
        val english = (1..30).map { RelativePath("Notes/House $it.md") }

        val texts = english.associateWith { "The house is on the hill and the river is near" } +
            (mention to "We had arepas once on the long trip to the coast with the family, and then it was late") +
            spanish.associateWith { "Las arepas que hace mi abuela son muy buenas: arepas de maíz con el queso" }

        texts.forEach { (note, text) ->
            val vector = if (note in english) EAST else NORTH
            index.put(VAULT, note, listOf(chunk(note, text)), listOf(vector))
        }

        val hits = (index.search(VAULT, "arepas", EAST, 20, null) as Outcome.Success).value
        val found = hits.filter { it.hasWords }.map { it.note }

        assertEquals(spanish.toSet() to listOf(mention), found.take(3).toSet() to found.drop(3))
    }

    // The second review of the word lists: English makes "gener" of "general" and Spanish of "género", and Spanish
    // makes "not" of "notes".
    @Test
    fun `a word is never found by what another language makes of a different one`() = runTest(testDispatcher) {
        val index = index()
        val house = RelativePath("House.md")
        val novel = RelativePath("Novela.md")

        listOf(
            house to "The general is in the house and it is not on the hill",
            novel to "El género de la novela es el de los años y con una trama"
        ).forEach { (note, text) -> index.put(VAULT, note, listOf(chunk(note, text)), listOf(EAST)) }

        val found = listOf("general", "género", "notes").map { word ->
            val hits = (index.search(VAULT, word, EAST, 10, null) as Outcome.Success).value
            hits.filter { it.hasWords }.map { it.note }
        }

        assertEquals(listOf(listOf(house), listOf(novel), emptyList()), found)
    }

    // The review of the word lists: Persian parts a word at the mark that joins it, and only its first half was looked
    // for, so "کتاب" ("book") passed for "کتاب‌خانه" ("library").
    @Test
    fun `a word its language parts into several is found by all of them, never by one`() = runTest(testDispatcher) {
        val index = index()
        val library = RelativePath("Library.md")
        val book = RelativePath("Book.md")

        listOf(
            library to "این کتاب\u200cخانه در شهر است و از آن من است",
            book to "این کتاب در خانه است و از آن من است",
            SONG to "The slow guitar is on the wall"
        ).forEach { (note, text) -> index.put(VAULT, note, listOf(chunk(note, text)), listOf(EAST)) }

        val found = listOf("کتاب\u200cخانه", "کتاب", "guitar").map { word ->
            val hits = (index.search(VAULT, word, EAST, 10, null) as Outcome.Success).value
            hits.filter { it.hasWords }.map { it.note }.toSet()
        }

        assertEquals(listOf(setOf(library), setOf(library, book), setOf(SONG)), found)
    }

    // The review of the word lists: the notes of an index made before were found by no word until all were put again.
    @Test
    fun `a note put before the languages is found by its words, and gives its vectors to be put again`() = runTest(
        testDispatcher
    ) {
        val index = index()
        index.clear(VAULT)
        val folder = root.listDirectoryEntries().single()

        FSDirectory.open(folder).use { directory ->
            IndexWriter(directory, IndexWriterConfig(SpanishAnalyzer())).use { writer ->
                listOf(NORTH, EAST).forEachIndexed { place, vector -> writer.addDocument(earlier(place, vector)) }
            }
        }

        index.put(VAULT, SONG, listOf(chunk(SONG, "The slow guitar is on the wall")), listOf(NORTH))

        val hits = (index.search(VAULT, "receta", EAST, 10, null) as Outcome.Success).value
        val vectors = (index.vectorsOf(VAULT, AREPAS) as Outcome.Success).value
        val none = (index.vectorsOf(VAULT, RelativePath("None.md")) as Outcome.Success).value

        assertEquals(
            listOf(setOf(AREPAS), mapOf(0 to NORTH.toList(), 1 to EAST.toList()), emptyMap<Int, FloatArray>()),
            listOf(
                hits.filter { it.hasWords }.map { it.note }.toSet(),
                vectors.mapValues { it.value.toList() },
                none
            )
        )
    }

    // A chunk as the index held it when all were read as Spanish.
    private fun earlier(place: Int, vector: FloatArray) = Document().apply {
        add(StringField("note", AREPAS.value, Field.Store.YES))
        add(StoredField("chunk", place))
        add(StoredField("headings", ""))
        add(StoredField("start", 0))
        add(StoredField("end", 1))
        add(TextField("text", "Mis recetas", Field.Store.NO))
        add(KnnFloatVectorField("vector", vector, VectorSimilarityFunction.DOT_PRODUCT))
    }

    @Test
    fun `the nearest chunks by meaning alone come closest first`() = runTest(
        testDispatcher
    ) {
        val index = index()

        index.put(
            VAULT,
            AREPAS,
            listOf(chunk(AREPAS, "masa")),
            listOf(EAST)
        )

        index.put(
            VAULT,
            SONG,
            listOf(chunk(SONG, "song")),
            listOf(NORTH)
        )

        val hits = (
            index.nearest(vaultPath = VAULT, vector = NORTH_EAST_ISH, limit = 2) as Outcome.Success
        ).value

        assertEquals(
            listOf(SONG, AREPAS),
            hits.map { it.note }
        )
    }

    @Test
    fun `a chunk has the words only if it holds all of them, and a search can keep to some notes`() =
        runTest(testDispatcher) {
            val index = index()

            index.put(
                VAULT,
                AREPAS,
                listOf(
                    chunk(AREPAS, "the corn flour")
                ),
                listOf(EAST)
            )

            index.put(
                VAULT,
                SONG,
                listOf(
                    chunk(SONG, "the slow guitar")
                ),
                listOf(NORTH)
            )

            val all = (
                index.search(VAULT, "the guitar", NORTH, limit = 10, only = null) as Outcome.Success
            ).value

            val some = (
                index.search(VAULT, "the", EAST, limit = 10, only = setOf(SONG)) as Outcome.Success
            ).value

            assertEquals(
                mapOf(SONG to true, AREPAS to false) to listOf(SONG),
                all.associate {
                    it.note to it.hasWords
                } to some.map { it.note }
            )
        }

    // Audit: a question of over 1,024 different words threw out of the search instead of answering.
    @Test
    fun `a very long question is answered from its first words`() = runTest(
        testDispatcher
    ) {
        val index = index()

        index.put(
            VAULT,
            SONG,
            listOf(chunk(SONG, "palabra1")),
            listOf(NORTH)
        )

        val question = (1..2_000).joinToString(" ") { "palabra$it" }

        val found = index.search(
            VAULT,
            question,
            NORTH,
            1,
            null
        )

        assertEquals(
            listOf(SONG),
            (found as Outcome.Success).value.map { it.note }
        )
    }

    // Audit: opening the index was outside the guard, so a folder that could not be read threw out of the search.
    @Test
    fun `an index folder that cannot be read is told, not thrown`() = runTest(
        testDispatcher
    ) {
        val index = index()

        index.put(
            VAULT,
            SONG,
            listOf(chunk(SONG, "song")),
            listOf(NORTH)
        )

        val folder = root.listDirectoryEntries().single()
        folder.toFile().deleteRecursively()
        Files.createFile(folder)

        assertEquals(
            Outcome.Failure(IndexError.Unavailable),
            index.nearest(VAULT, NORTH, 1)
        )
    }

    @Test
    fun `a note put again replaces its chunks, a removed one is gone, and clearing empties the vault`() = runTest(
        testDispatcher
    ) {
        val index = index()

        index.put(
            VAULT,
            AREPAS,
            listOf(chunk(AREPAS, "one"), chunk(AREPAS, "two", 1)),
            listOf(EAST, EAST)
        )

        index.put(
            VAULT,
            AREPAS,
            listOf(chunk(AREPAS, "only")),
            listOf(EAST)
        )

        index.put(
            VAULT,
            SONG,
            listOf(chunk(SONG, "song")),
            listOf(NORTH)
        )

        val afterReplace = notesFound(index, "", EAST)

        index.remove(VAULT, SONG)

        val afterRemove = notesFound(index, "", EAST)

        index.clear(VAULT)

        assertEquals(
            listOf(listOf(AREPAS, SONG), listOf(AREPAS), emptyList()),
            listOf(
                afterReplace,
                afterRemove,
                notesFound(index, "", EAST)
            )
        )
    }

    @Test
    fun `what is put stays on disk for the next run, one index per vault`() = runTest(
        testDispatcher
    ) {
        index().put(
            VAULT,
            AREPAS,
            listOf(chunk(AREPAS, "masa")),
            listOf(EAST)
        )

        index().put(
            OTHER_VAULT,
            SONG,
            listOf(chunk(SONG, "song")),
            listOf(NORTH)
        )

        assertEquals(
            listOf(listOf(AREPAS), listOf(SONG)),
            listOf(
                notesFound(index(), "", EAST, VAULT),
                notesFound(index(), "", EAST, OTHER_VAULT)
            )
        )
    }

    @Test
    fun `an index another Notekea is writing makes a change wait, and an empty one finds nothing`() = runTest(
        testDispatcher
    ) {
        val index = index()

        val empty = notesFound(index, "masa", EAST)

        index.put(
            VAULT,
            AREPAS,
            listOf(chunk(AREPAS, "masa")),
            listOf(EAST)
        )

        val folder = root.listDirectoryEntries().single()

        val busy = FSDirectory.open(folder).use { directory ->
            IndexWriter(directory, IndexWriterConfig()).use {
                index.remove(VAULT, AREPAS)
            }
        }

        assertEquals(
            emptyList<RelativePath>() to Outcome.Failure(IndexError.Busy),
            empty to busy
        )
    }

    @Test
    fun `clearing makes a damaged index usable again, and leaves another vault's alone`() = runTest(testDispatcher) {
        val index = index()
        index.put(VAULT, AREPAS, listOf(chunk(AREPAS, "masa")), listOf(EAST))
        val folder = root.listDirectoryEntries().single()
        index.put(OTHER_VAULT, SONG, listOf(chunk(SONG, "song")), listOf(NORTH))

        folder
            .listDirectoryEntries("segments_*")
            .forEach { Files.write(it, byteArrayOf(1, 2, 3)) }

        val damaged = index.put(VAULT, AREPAS, listOf(chunk(AREPAS, "masa")), listOf(EAST))
        val cleared = index.clear(VAULT)
        val afterClear = notesFound(index, "", EAST)
        index.put(VAULT, SONG, listOf(chunk(SONG, "song")), listOf(NORTH))

        assertEquals(
            listOf<Any?>(
                Outcome.Failure(IndexError.Unavailable),
                Outcome.Success(Unit),
                emptyList<RelativePath>(),
                listOf(SONG),
                listOf(SONG)
            ),
            listOf(
                damaged,
                cleared,
                afterClear,
                notesFound(index, "", NORTH),
                notesFound(index, "", NORTH, OTHER_VAULT)
            )
        )
    }

    @Test
    fun `an index another Notekea is writing is not cleared under it`() = runTest(testDispatcher) {
        val index = index()
        index.put(VAULT, AREPAS, listOf(chunk(AREPAS, "masa")), listOf(EAST))
        val folder = root.listDirectoryEntries().single()

        val cleared = FSDirectory.open(folder).use { directory ->
            IndexWriter(directory, IndexWriterConfig()).use { index.clear(VAULT) }
        }

        assertEquals(
            Outcome.Failure(IndexError.Busy) to listOf(AREPAS),
            cleared to notesFound(index, "", EAST)
        )
    }

    private suspend fun notesFound(
        index: LuceneVectorIndex,
        text: String,
        vector: FloatArray,
        vaultPath: String = VAULT
    ): List<RelativePath> = (
        index.search(
            vaultPath = vaultPath,
            text = text,
            vector = vector,
            limit = 10,
            only = null
        ) as Outcome.Success
    ).value.map { it.note }

    private companion object {
        const val VAULT = "/home/ana/Notes"
        const val OTHER_VAULT = "/home/ana/Work"
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val SONG = RelativePath("Music/Song.md")
        val EAST = floatArrayOf(1f, 0f, 0f, 0f)
        val NORTH = floatArrayOf(0f, 1f, 0f, 0f)
        val NORTH_EAST_ISH = floatArrayOf(0.6f, 0.8f, 0f, 0f)

        fun chunk(note: RelativePath, text: String, index: Int = 0) = NoteChunk(
            note,
            index,
            listOf("Title"),
            0 until text.length,
            text,
            1
        )
    }
}
