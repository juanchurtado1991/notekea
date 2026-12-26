package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.LuceneWordForms
import app.notekea.core.notes.data.NoteLanguages
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A search names every note that writes a word as asked, and apart those that write one that looks like it. */
class SearchNearWordsTest {
    private val store = FakeNoteContentStore()

    @Test
    fun `a plural is shown beside its word, and so is another word that looks like it`() = runTest {
        val said = searchedOn(
            "es",
            "casa",
            "etiqueta todas las notas que hablan de la casa",
            "La casa es de mis padres.",
            "Vimos dos casas en el centro.",
            "El caso se cierra mañana.",
            "Hoy no hay nada."
        )

        assertEquals(
            "search \"casa\":\nEvery note that writes \"casa\" (1): 0\n" +
                "Other notes write words that look like \"casa\", the same word or another: " +
                "\"casas\" (1): 1; \"caso\" (1): 2",
            said.forModel
        )
    }

    // Tagged with "every note that writes puerto", a note about a door would be tagged for a harbour.
    @Test
    fun `a word that only looks like the one asked is never among every note that writes it`() = runTest {
        val said = searchedOn(
            "es",
            "puerto",
            "busca las notas del puerto",
            "El puerto está lleno.",
            "La puerta está abierta."
        )

        assertEquals(
            listOf(
                "Every note that writes \"puerto\" (1): 0",
                "Other notes write words that look like \"puerto\", the same word or another: \"puerta\" (1): 1"
            ),
            said.forModel.lines().drop(1)
        )
    }

    @Test
    fun `a plural that changes its ending is found, in Italian, German and Russian`() = runTest {
        val found = listOf(
            searched("libro", "aggiungi il tag alle note che parlano di un libro", "I libri sono nella borsa."),
            searched("Haus", "welche Notizen sind über das Haus und den Garten?", "Die Häuser der Stadt sind alt."),
            searched("книга", "какие заметки о том, что это была за книга?", "На полке стоят книги.")
        )

        assertEquals(
            listOf("libro" to "libri", "haus" to "häuser", "книга" to "книги").map { (asked, near) ->
                "Other notes write words that look like \"$asked\", the same word or another: \"$near\" (1): 0"
            },
            found.map { it.forModel.lines().last() }
        )
    }

    // The code review of 2026-12-02: matched as a whole word only, "invoice" no longer found "invoices".
    @Test
    fun `a word is shown beside its plural, and a plural beside its word`() = runTest {
        val notes = arrayOf("Paid two invoices today.", "One invoice is still open.", "Nothing to pay.")
        val task = "which notes mention an invoice?"

        assertEquals(
            listOf(
                listOf(
                    "Every note that writes \"invoice\" (1): 1",
                    "Other notes write words that look like \"invoice\", the same word or another: \"invoices\" (1): 0"
                ),
                listOf(
                    "Every note that writes \"invoices\" (1): 0",
                    "Other notes write words that look like \"invoices\", the same word or another: \"invoice\" (1): 1"
                )
            ),
            listOf("invoice", "invoices").map { searched(it, task, *notes).forModel.lines().drop(1) }
        )
    }

    // The code review of 2026-12-03: "notes" without its "es" is "not", and every note that wrote "not" was named.
    @Test
    fun `a plural's singular is shown, and the other way to cut it is no word of it`() = runTest {
        val notes = arrayOf(
            "Meeting notes for the launch.",
            "Do not forget the meeting note.",
            "It was not a meeting.",
            "Dos reuniones y una reunion."
        )

        assertEquals(
            listOf(
                listOf(
                    "Every note that writes \"meeting notes\" (1): 0",
                    "Other notes write words that look like \"meeting notes\", the same word or another: " +
                        "\"note\" (1): 1"
                ),
                listOf("Every note that writes \"reuniones\" (1): 3")
            ),
            listOf("meeting notes", "reuniones").map { query ->
                searched(query, "which notes are about meetings?", *notes).forModel.lines().drop(1)
            }
        )
    }

    @Test
    fun `a note that only writes a word that looks like it is no source of the search`() = runTest {
        val said = searchedOn("es", "puerto", "busca las notas del puerto", "La puerta está abierta.")

        assertEquals(listOf(false, emptyList<String>()), listOf(said.isEmpty, said.notes))
    }

    @Test
    fun `the words that look like it name as many notes as the search may, and the rest are counted`() = runTest {
        val notes = Array(45) { if (it < 42) "Dos casas." else "Un caso." }
        val said = searchedOn("es", "casa", "etiqueta todas las notas que hablan de la casa", *notes)

        val shown = (0 until 42)
            .map { "$it" }
            .sorted()
            .take(40)
            .joinToString(", ")

        assertEquals(
            "Other notes write words that look like \"casa\", the same word or another: " +
                "\"casas\" (42): $shown, and 2 more; more such words: 1",
            said.forModel.lines().last()
        )
    }

    @Test
    fun `a word that no note writes nor looks like finds nothing`() = runTest {
        val said = searched("寿司屋", "寿司屋のノート", "寿司を食べた。", "Un caso.")

        assertEquals(listOf(true, "search \"寿司屋\": nothing found."), listOf(said.isEmpty, said.forModel))
    }

    // The [notes] are named by their place, "0" the first.
    private suspend fun searched(query: String, task: String, vararg notes: String): ToolResult =
        searchedOn("en", query, task, *notes)

    // On a computer in [language], which settles the language of a request too short to tell it.
    private suspend fun searchedOn(
        language: String,
        query: String,
        task: String,
        vararg notes: String
    ): ToolResult {
        store.texts.clear()
        val paths = notes.indices.map { RelativePath("$it.md") }
        paths.zip(notes).forEach { (path, text) -> store.texts[path] = text }

        // A cache of its own: the notes of two searches have the same names.
        val cache = NoteTextCache(store)
        val passages = PassageSearch(FakeTextEmbedder(), FakeVectorIndex(), cache, FakeLlmEngine())

        return SearchTool(passages, cache, LuceneWordForms(NoteLanguages(language))).run(
            ToolCall(SearchTool.NAME, mapOf(SearchTool.QUERY to query)),
            ToolContext(VAULT, paths.map { entry(it.value) }, TurnTask(task), null)
        )
    }
}
