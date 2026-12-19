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
    private val cache = NoteTextCache(contentStore = store)

    private val days = (20..23).map { RelativePath(value = "Journal/2026-10-$it.md") }

    private val search = SearchTool(
        passageSearch = PassageSearch(
            textEmbedder = FakeTextEmbedder(),
            vectorIndex = FakeVectorIndex(),
            noteTextCache = cache,
            llmEngine = engine
        ),
        noteTextCache = cache
    )

    @Test
    fun `every note that writes the words is named, and the others are not`() = runTest {
        store.texts[days[0]] = "Watered the Garden after work."
        store.texts[days[1]] = "A quiet day at the office."
        store.texts[days[2]] = "Planted beans in the garden."
        store.texts[days[3]] = "Read a book."

        val said = search.run(
            call = ToolCall(
                name = SearchTool.NAME,
                arguments = mapOf(SearchTool.QUERY to "garden")
            ),
            context = ToolContext(
                vaultPath = VAULT,
                notes = days.map { entry(path = it.value) },
                task = "tag the journal notes that mention the garden with garden-days",
                openNote = null
            )
        ).forModel

        assertTrue(
            actual = "Every note that writes \"garden\" (2): Journal/2026-10-20, Journal/2026-10-22" in said,
            message = said
        )
    }

    // The developer's thumbs (2026-12-10): "Study Cards" found a contract's passage, which the 12B linked, and not the
    // chart whose name writes it.
    @Test
    fun `the notes and charts whose name writes the words are named first`() = runTest {
        val chart = RelativePath(value = "Ecosistema Qwen y Study Cards.canvas")
        store.texts[days[0]] = "Watered the Garden after work."

        val said = search.run(
            call = ToolCall(
                name = SearchTool.NAME,
                arguments = mapOf(SearchTool.QUERY to "study cards")
            ),
            context = ToolContext(
                vaultPath = VAULT,
                notes = days.map { entry(path = it.value) },
                task = "conecta el grafico Ecosistema Qwen y Study Cards con la nota de Qwen 4",
                openNote = null,
                charts = setOf(chart)
            )
        ).forModel

        assertEquals(
            expected = "search \"study cards\":\nNamed so: Ecosistema Qwen y Study Cards (a chart)",
            actual = said
        )
    }

    // The code review of 2026-11-22: a word in quotes, in brackets or after "¿" kept its mark and matched no note.
    @Test
    fun `a word written in quotes, in brackets or after an opening question mark is still found`() =
        runTest {
            store.texts[days[0]] = "Watered the Garden after work."
            store.texts[days[1]] = "A quiet day at the office."

            val said = search.run(
                call = ToolCall(
                    name = SearchTool.NAME,
                    arguments = mapOf(SearchTool.QUERY to "¿\"garden\" (work)?")
                ),
                context = ToolContext(
                    vaultPath = VAULT,
                    notes = days.take(n = 2).map { entry(path = it.value) },
                    task = "which notes mention the garden and work?",
                    openNote = null
                )
            ).forModel

            assertTrue(
                actual = "Every note that writes \"garden work\" (1): Journal/2026-10-20" in said,
                message = said
            )
        }

    // The code review of 2026-12-01: "cat" matched "category", and "cafe" missed "Café".
    @Test
    fun `a note writes a word only as a whole word, with or without its accents`() = runTest {
        store.texts[days[0]] = "Fed the cat at the Café."
        store.texts[days[1]] = "A new category for the cafe."

        val said = search.run(
            call = ToolCall(
                name = SearchTool.NAME,
                arguments = mapOf(SearchTool.QUERY to "cat cafe")
            ),
            context = ToolContext(
                vaultPath = VAULT,
                notes = days.take(n = 2).map { entry(path = it.value) },
                task = "every note that writes cat and cafe",
                openNote = null
            )
        ).forModel

        assertTrue(
            actual = "Every note that writes \"cat cafe\" (1): Journal/2026-10-20\n" in "$said\n",
            message = said
        )
    }

    // The code review of 2026-12-02: matched as a whole word only, "invoice" no longer found "invoices".
    @Test
    fun `a word is written by its plural, and a plural by its word`() = runTest {
        store.texts[days[0]] = "Paid two invoices today."
        store.texts[days[1]] = "One invoice is still open."
        store.texts[days[2]] = "Nothing to pay."

        val found = listOf("invoice", "invoices").map { query ->
            search.run(
                call = ToolCall(
                    name = SearchTool.NAME,
                    arguments = mapOf(SearchTool.QUERY to query)
                ),
                context = ToolContext(
                    vaultPath = VAULT,
                    notes = days.take(n = 3).map { entry(path = it.value) },
                    task = "which notes mention an invoice?",
                    openNote = null
                )
            ).forModel
        }

        val named = "(2): Journal/2026-10-20, Journal/2026-10-21"

        assertEquals(
            expected = listOf(true, true),
            actual = found.map { said ->
                named in said
            }
        )
    }

    // The code review of 2026-12-03: "notes" without its "es" is "not", and every note that wrote "not" was named.
    @Test
    fun `a plural is its singular the notes write, and the other way to cut it is no word of it`() =
        runTest {
            store.texts[days[0]] = "Meeting notes for the launch."
            store.texts[days[1]] = "Do not forget the meeting note."
            store.texts[days[2]] = "It was not a meeting."
            store.texts[days[3]] = "Dos reuniones y una reunion."

            val said = listOf("meeting notes", "reuniones").map { query ->
                search.run(
                    call = ToolCall(
                        name = SearchTool.NAME,
                        arguments = mapOf(SearchTool.QUERY to query)
                    ),
                    context = ToolContext(
                        vaultPath = VAULT,
                        notes = days.map { entry(path = it.value) },
                        task = "which notes are about meetings?",
                        openNote = null
                    )
                ).forModel
            }

            assertEquals(
                expected = listOf(true, true),
                actual = listOf(
                    "(2): Journal/2026-10-20, Journal/2026-10-21" in said[0],
                    "(1): Journal/2026-10-23" in said[1]
                )
            )
        }
}
