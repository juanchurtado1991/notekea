package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A search names every note that writes its words, not only the best passages: the loop's fifth run tagged all six
 * journal notes for "the ones that mention the garden", as four passages showed none of them.
 */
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

        val said = search
            .run(
                ToolCall(
                    SearchTool.NAME,
                    mapOf(SearchTool.QUERY to "garden")
                ),
                ToolContext(
                    VAULT,
                    days.map { entry(it.value) },
                    "tag the journal notes that mention the garden with garden-days",
                    null
                )
            ).forModel

        assertTrue(
            "Every note that writes \"garden\" (2): Journal/2026-10-20, Journal/2026-10-22" in said,
            said
        )
    }

    // The developer's thumbs (2026-12-10): "Study Cards" found a contract's passage, which the 12B linked, and not the
    // chart whose name writes it.
    @Test
    fun `the notes and charts whose name writes the words are named first`() = runTest {
        val chart = RelativePath("Ecosistema Qwen y Study Cards.canvas")
        store.texts[days[0]] = "Watered the Garden after work."

        val said = search
            .run(
                ToolCall(
                    SearchTool.NAME,
                    mapOf(SearchTool.QUERY to "study cards")
                ),
                ToolContext(
                    VAULT,
                    days.map { entry(it.value) },
                    "conecta el grafico Ecosistema Qwen y Study Cards con la nota de Qwen 4",
                    null,
                    charts = setOf(chart)
                )
            ).forModel

        assertEquals(
            "search \"study cards\":\nNamed so: Ecosistema Qwen y Study Cards (a chart)",
            said
        )
    }

    // The code review of 2026-11-22: a word in quotes, in brackets or after "¿" kept its mark and matched no note.
    @Test
    fun `a word written in quotes, in brackets or after an opening question mark is still found`() = runTest {
        store.texts[days[0]] = "Watered the Garden after work."
        store.texts[days[1]] = "A quiet day at the office."

        val said = search
            .run(
                ToolCall(
                    SearchTool.NAME,
                    mapOf(SearchTool.QUERY to "¿\"garden\" (work)?")
                ),
                ToolContext(
                    VAULT,
                    days.take(n = 2).map { entry(it.value) },
                    "which notes mention the garden and work?",
                    null
                )
            ).forModel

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

        val said = search
            .run(
                ToolCall(
                    SearchTool.NAME,
                    mapOf(SearchTool.QUERY to "cat cafe")
                ),
                ToolContext(
                    VAULT,
                    days.take(n = 2).map { entry(it.value) },
                    "every note that writes cat and cafe",
                    null
                )
            ).forModel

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
            search
                .run(
                    ToolCall(
                        SearchTool.NAME,
                        mapOf(SearchTool.QUERY to query)
                    ),
                    ToolContext(
                        VAULT,
                        days.take(n = 3).map { entry(it.value) },
                        "which notes mention an invoice?",
                        null
                    )
                ).forModel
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
            search
                .run(
                    ToolCall(
                        SearchTool.NAME,
                        mapOf(SearchTool.QUERY to query)
                    ),
                    ToolContext(
                        VAULT,
                        days.map { entry(it.value) },
                        "which notes are about meetings?",
                        null
                    )
                ).forModel
        }

        assertEquals(
            listOf(true, true),
            listOf(
                "(2): Journal/2026-10-20, Journal/2026-10-21" in said[0],
                "(1): Journal/2026-10-23" in said[1]
            )
        )
    }
}
