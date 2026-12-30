package app.notekea.core.notes.domain.cards

import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import kotlin.test.Test
import kotlin.test.assertEquals

class StudyDeckTest {
    @Test
    fun `a deck is tagged by a tag, never by a link's heading nor a list item of the words`() {
        val texts = listOf(
            "#flashcards\nQ::A",
            "Spanish #Flashcards/spanish",
            "---\ntags: [flashcards]\n---\nQ::A",
            "---\ntags:\n  - flashcards\n---\nQ::A",
            "See [[Decks#Flashcards]]",
            "Packing:\n- flashcards\n- pens",
            "```\n#flashcards\n```",
            "#flashcardsextra"
        )

        assertEquals(listOf(true, true, true, true, false, false, false, false), texts.map { StudyDeck.isTagged(it) })
    }

    @Test
    fun `the editor's properties tag a deck as the whole note's do`() {
        val properties = listOf("tags: [flashcards]", "tags:\n  - flashcards", "aliases: [flashcards]", "")

        val tagged = properties.map {
            StudyDeck.isTagged(FrontmatterBlocks.headerOf(properties = it) + "Q::A")
        }

        assertEquals(listOf(true, true, false, false), tagged)
    }
}
