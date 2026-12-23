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

    // The code review of 2026-12-02: matched as a whole word only, "invoice" no longer found "invoices".
    @Test
    fun `a word is written by its plural, and a plural by its word`() = runTest {
        store.texts[days[0]] = "Paid two invoices today."
        store.texts[days[1]] = "One invoice is still open."
        store.texts[days[2]] = "Nothing to pay."

        val found = listOf("invoice", "invoices").map { query ->
            replyOf(
                search,
                ToolContext(
                    VAULT,
                    days.take(n = 3).map { entry(it.value) },
                    TurnTask("which notes mention an invoice?"),
                    null
                ),
                SearchTool.QUERY to query
            )
        }

        val named = "(2): Journal/2026-10-20, Journal/2026-10-21"

        assertEquals(
            listOf(true, true),
            found.map { said ->
                named in said
            }
        )
    }

    // The code review of 2026-12-03: "notes" without its "es" is "not", and every note that wrote "not" was named.
    @Test
    fun `a plural is its singular the notes write, and the other way to cut it is no word of it`() = runTest {
        store.texts[days[0]] = "Meeting notes for the launch."
        store.texts[days[1]] = "Do not forget the meeting note."
        store.texts[days[2]] = "It was not a meeting."
        store.texts[days[3]] = "Dos reuniones y una reunion."

        val said = listOf("meeting notes", "reuniones").map { query ->
            replyOf(
                search,
                ToolContext(
                    VAULT,
                    days.map { entry(it.value) },
                    TurnTask("which notes are about meetings?"),
                    null
                ),
                SearchTool.QUERY to query
            )
        }

        assertEquals(
            listOf(true, true),
            listOf(
                "(2): Journal/2026-10-20, Journal/2026-10-21" in said[0],
                "(1): Journal/2026-10-23" in said[1]
            )
        )
    }

    private companion object {
        const val UNDER_THE_GATE = -9f
    }
}
