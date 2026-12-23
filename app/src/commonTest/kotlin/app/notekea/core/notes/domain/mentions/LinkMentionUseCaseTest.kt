package app.notekea.core.notes.domain.mentions

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkMentionUseCaseTest {
    private val store = FakeNoteContentStore()
    private val linkMention = LinkMentionUseCase(
        store,
        ApplyLinkUpdatesUseCase(store)
    )
    private val note = entry(
        AREPAS,
        metadata = NoteMetadata.NONE.copy(aliases = listOf("Corn cakes"))
    )

    @Test
    fun `the words become a link, keeping how they were written, and the frontmatter stays`() = runTest {
        val texts = listOf(
            "---\ntags: [trip]\n---\nWe ate Arepas.",
            "We ate arepas.",
            "We ate corn cakes."
        )

        val linked = texts.map { text ->
            link(
                text,
                text.substringAfter(delimiter = "ate ").dropLast(1)
            )
        }

        assertEquals(
            listOf(
                true to "---\ntags: [trip]\n---\nWe ate [[Arepas]].",
                true to "We ate [[Arepas|arepas]].",
                true to "We ate [[Arepas|corn cakes]]."
            ),
            linked
        )
    }

    @Test
    fun `a name the text writes with its accents otherwise is linked as it is written`() = runTest {
        val target = RelativePath("Recipes/Cafe\u0301.md")
        store.texts[LISBON] = "A caf\u00E9."

        linkMention(VAULT, LISBON, mapOf(target to (2 until 6)), notesOf(entry(target.value)))

        assertEquals("A [[Cafe\u0301|caf\u00E9]].", store.texts.getValue(LISBON))
    }

    // Bug hunt 2026-11-17 (G4): `[[Pan [del dia]]]` was written, a link that never resolves.
    @Test
    fun `a note whose name a wiki link cannot hold is linked with a Markdown link`() = runTest {
        val target = RelativePath("Recipes/Pan [del dia].md")
        store.texts[LISBON] = "We ate Pan [del dia]."

        val linked = linkMention(
            VAULT,
            LISBON,
            mapOf(target to (7 until 20)),
            notesOf(entry(target.value))
        ) != null

        assertEquals(
            true to "We ate [Pan \\[del dia\\]](../Recipes/Pan%20[del%20dia].md).",
            linked to store.texts.getValue(LISBON)
        )
    }

    // Audit: a plain `|` in a table row ended the cell in the middle of the link.
    @Test
    fun `in a table the bar before the words is escaped`() = runTest {
        assertEquals(
            true to "| We ate [[Arepas\\|arepas]]. | x |",
            link("| We ate arepas. | x |", "arepas")
        )
    }

    @Test
    fun `nothing is written when the words there are no longer the note's name`() = runTest {
        store.texts[LISBON] = "We ate tacos."

        val linked = linkMention(
            VAULT,
            LISBON,
            mapOf(note.file.path to 7..10),
            notesOf(note)
        ) != null

        assertEquals(
            false to "We ate tacos.",
            linked to store.texts.getValue(LISBON)
        )
    }

    @Test
    fun `several names are linked in one write, and one changed since is left`() = runTest {
        val text = "We ate arepas in Bogotá with tacos."
        val bogota = entry("Travel/Bogotá.md")
        val hogao = entry("Recipes/Hogao.md")
        store.texts[LISBON] = text

        val places = mapOf(note to "arepas", bogota to "Bogotá", hogao to "tacos").entries.associate { (named, words) ->
            val start = text.indexOf(words)
            named.file.path to (start until start + words.length)
        }

        val rewrite = linkMention(VAULT, LISBON, places, notesOf(note, bogota, hogao))
        val linked = "We ate [[Arepas|arepas]] in [[Bogotá]] with tacos."

        assertEquals(
            listOf(NoteRewrite(LISBON, text, linked), linked),
            listOf(rewrite, store.texts[LISBON])
        )
    }

    private suspend fun link(text: String, words: String): Pair<Boolean, String> {
        store.texts[LISBON] = text
        val body = NoteDocument.fromText(text).body
        val start = body.indexOf(words)

        val linked = linkMention(
            VAULT,
            LISBON,
            mapOf(note.file.path to (start until start + words.length)),
            notesOf(note)
        ) != null

        return linked to store.texts.getValue(LISBON)
    }

    private fun notesOf(vararg named: NoteEntry) = (named.toList() + entry(LISBON.value)).associateBy { it.file.path }

    private companion object {
        const val AREPAS = "Recipes/Arepas.md"
        val LISBON = RelativePath("Travel/Lisbon.md")
    }
}
