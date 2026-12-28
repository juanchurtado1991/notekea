package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A search names every note that writes its words, not only the best passages. */
class SearchEveryNoteTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val days = (20..23).map { RelativePath("Journal/2026-10-$it.md") }

    private val search = SearchTool(
        PassageSearch(
            FakeTextEmbedder(),
            FakeVectorIndex(),
            cache,
            engine
        ),
        cache
    )

    @Test
    fun `every note that writes the words is named, and the others are not`() = runTest {
        store.texts[days[0]] = "Watered the Garden after work."
        store.texts[days[1]] = "A quiet day at the office."
        store.texts[days[2]] = "Planted beans in the garden."
        store.texts[days[3]] = "Read a book."

        val said = replyOf(
            search,
            ToolContext(
                VAULT,
                days.map { entry(it.value) },
                TurnTask("tag the journal notes that mention the garden with garden-days"),
                null
            ),
            SearchTool.QUERY to "garden"
        )

        assertTrue(
            "Every note that writes \"garden\" (2): Journal/2026-10-20, Journal/2026-10-22" in said,
            said
        )
    }

    @Test
    fun `a word with its accent written apart is found`() = runTest {
        store.texts[days[0]] = "A day in Ma\u0301laga."

        val said = replyOf(
            search,
            ToolContext(VAULT, days.map { entry(it.value) }, TurnTask("tag the notes of Málaga"), null),
            SearchTool.QUERY to "Málaga"
        )

        assertTrue("Every note that writes \"malaga\" (1): Journal/2026-10-20" in said, said)
    }

    // The developer's thumbs (2026-12-10): "Study Cards" found a contract's passage, which the 12B linked, and not the
    // chart whose name writes it.
    @Test
    fun `the notes and charts whose name writes the words are named first`() = runTest {
        val chart = RelativePath("Ecosistema Qwen y Study Cards.canvas")
        store.texts[days[0]] = "Watered the Garden after work."

        val said = replyOf(
            search,
            ToolContext(
                VAULT,
                days.map { entry(it.value) },
                TurnTask("conecta el grafico Ecosistema Qwen y Study Cards con la nota de Qwen 4"),
                null,
                charts = setOf(chart)
            ),
            SearchTool.QUERY to "study cards"
        )

        assertEquals(
            "search \"study cards\":\nNamed so: Ecosistema Qwen y Study Cards (a chart)",
            said
        )
    }

    // "Books by Herbert", the author only in the frontmatter: under the gate, the passages give none of them.
    @Test
    fun `the notes whose properties hold a word are listed, also when a passage of theirs is`() = runTest {
        val books = listOf("Dune.md" to "Frank Herbert", "Emma.md" to "Jane Austen").map { (path, author) ->
            val property = NoteProperty("author", PropertyValue.Text(author))
            entry(path, metadata = NoteMetadata.NONE.copy(properties = listOf(property)))
        }

        engine.scoreOf = { _, _ -> UNDER_THE_GATE }
        val unscored = booksBy("herbert", books)
        engine.scoreOf = { _, _ -> 0f }

        assertEquals(
            listOf(
                "search \"herbert\":\n- Dune (properties: author: Frank Herbert)",
                "search \"herbert\":\n- Dune: Dune — author: Frank Herbert\n- Dune (properties: author: Frank Herbert)"
            ),
            listOf(unscored, booksBy("herbert", books))
        )
    }

    private suspend fun booksBy(author: String, books: List<NoteEntry>): String = replyOf(
        search,
        ToolContext(VAULT, books, TurnTask("which books by $author do I have?"), null),
        SearchTool.QUERY to author
    )

    // The code review of 2026-11-22: a word in quotes, in brackets or after "¿" kept its mark and matched no note.
    @Test
    fun `a word written in quotes, in brackets or after an opening question mark is still found`() = runTest {
        store.texts[days[0]] = "Watered the Garden after work."
        store.texts[days[1]] = "A quiet day at the office."

        val said = replyOf(
            search,
            ToolContext(
                VAULT,
                days.take(n = 2).map { entry(it.value) },
                TurnTask("which notes mention the garden and work?"),
                null
            ),
            SearchTool.QUERY to "¿\"garden\" (work)?"
        )

        assertTrue(
            "Every note that writes \"garden work\" (1): Journal/2026-10-20" in said,
            said
        )
    }

    // The code review of 2026-12-01: "cat" matched "category", and "cafe" missed "Café".
    @Test
    fun `a note writes a word only as a whole word, with or without its accents`() = runTest {
        store.texts[days[0]] = "Fed the cat at the Café."
        store.texts[days[1]] = "A new category for the cafe."

        val said = replyOf(
            search,
            ToolContext(
                VAULT,
                days.take(n = 2).map { entry(it.value) },
                TurnTask("every note that writes cat and cafe"),
                null
            ),
            SearchTool.QUERY to "cat cafe"
        )

        assertTrue(
            "Every note that writes \"cat cafe\" (1): Journal/2026-10-20\n" in "$said\n",
            said
        )
    }

    // The code review of 2026-12-02: matched as a whole word only, "invoice" no longer found "invoices". German writes
    // its plurals otherwise.
    @Test
    fun `a word is told apart from its plural, and a plural from its word, in any language`() = runTest {
        val said = listOf("invoice", "invoices", "Rechnung").map { query ->
            linesOf(
                query,
                "Paid two invoices today.",
                "One invoice is still open.",
                "Zwei Rechnungen sind offen.",
                "Nothing to pay."
            )
        }

        assertEquals(
            listOf(
                listOf("Every note that writes \"invoice\" (1): 1", "$ALIKE\"invoices\" (1): 0"),
                listOf("Every note that writes \"invoices\" (1): 0", "$ALIKE\"invoice\" (1): 1"),
                listOf("$ALIKE\"rechnungen\" (1): 2")
            ),
            said
        )
    }

    // Tagged with "every note that writes Luis", Luisa's would be tagged for him.
    @Test
    fun `a word that only begins as the one asked is never among every note that writes it`() = runTest {
        val said = linesOf("Luis", "Lunch with Luis.", "Luisa called.", "Luis and Luisa came.")

        assertEquals(listOf("Every note that writes \"luis\" (2): 0, 2", "$ALIKE\"luisa\" (1): 1"), said)
    }

    // The code review of 2026-12-03: "notes" without its "es" is "not", and every note that wrote "not" was named.
    @Test
    fun `only the word asked that a note lacks is told by one alike, and a shorter word is none`() = runTest {
        val notes = arrayOf(
            "Meeting notes for the launch.",
            "Do not forget the meeting note.",
            "It was not a meeting.",
            "Dos reuniones y una reunion."
        )

        assertEquals(
            listOf(
                listOf("Every note that writes \"meeting notes\" (1): 0", "$ALIKE\"note\" (1): 1"),
                listOf("Every note that writes \"reuniones\" (1): 3")
            ),
            listOf("meeting notes", "reuniones").map { linesOf(it, *notes) }
        )
    }

    @Test
    fun `both lines name together as many notes as one may, and the words left out are counted`() = runTest {
        val notes = List(30) { "One recipe." } + List(12) { "Two recipes." } + "A reciped cake."
        val said = linesOf("recipe", *notes.toTypedArray())

        val every = (0 until 30).map { "$it" }.sorted()
        val alike = (30 until 40).joinToString(", ")

        assertEquals(
            listOf(
                "Every note that writes \"recipe\" (30): ${every.joinToString(", ")}",
                "$ALIKE\"recipes\" (12): $alike, and 2 more; 1 more such words"
            ),
            said
        )
    }

    // What the search says after its passages, of [notes] named by their place, "0" the first.
    private suspend fun linesOf(query: String, vararg notes: String): List<String> {
        val texts = notes.withIndex().associate { (place, text) -> RelativePath("$place.md") to text }
        val store = FakeNoteContentStore().apply { this.texts += texts }
        val cache = NoteTextCache(store)
        val passages = PassageSearch(FakeTextEmbedder(), FakeVectorIndex(), cache, engine)

        val said = replyOf(
            SearchTool(passages, cache),
            ToolContext(VAULT, texts.keys.map { entry(it.value) }, TurnTask(query), null),
            SearchTool.QUERY to query
        )

        return said.lines().filter { it.startsWith("Every note") || it.startsWith(ALIKE) }
    }

    private companion object {
        const val UNDER_THE_GATE = -9f
        const val ALIKE = "Others write a word like it, the same or another: "
    }
}
