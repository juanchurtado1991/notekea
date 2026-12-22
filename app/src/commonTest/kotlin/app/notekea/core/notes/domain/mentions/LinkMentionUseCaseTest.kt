package app.notekea.core.notes.domain.mentions

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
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

    // Bug hunt 2026-11-17 (G4): `[[Pan [del dia]]]` was written, a link that never resolves.
    @Test
    fun `a note whose name a wiki link cannot hold is linked with a Markdown link`() = runTest {
        val target = RelativePath("Recipes/Pan [del dia].md")
        store.texts[LISBON] = "We ate Pan [del dia]."

        val linked = linkMention(
            VAULT,
            mentionAt(7 until 20),
            entry(target.value),
            listOf(target, LISBON)
        )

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
            mentionAt(7..10),
            note,
            NOTES
        )

        assertEquals(
            false to "We ate tacos.",
            linked to store.texts.getValue(LISBON)
        )
    }

    private suspend fun link(text: String, words: String): Pair<Boolean, String> {
        store.texts[LISBON] = text
        val body = NoteDocument.fromText(text).body
        val start = body.indexOf(words)

        val linked = linkMention(
            VAULT,
            mentionAt(start until start + words.length),
            note,
            NOTES
        )

        return linked to store.texts.getValue(LISBON)
    }

    private fun mentionAt(range: IntRange) = NoteMention(
        LISBON,
        range,
        1,
        "",
        IntRange.EMPTY
    )

    private companion object {
        const val AREPAS = "Recipes/Arepas.md"
        val LISBON = RelativePath("Travel/Lisbon.md")
        val NOTES = listOf(RelativePath(AREPAS), LISBON)
    }
}
