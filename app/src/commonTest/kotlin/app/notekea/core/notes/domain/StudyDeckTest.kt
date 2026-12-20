package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import kotlin.test.Test
import kotlin.test.assertEquals

/** A deck is tagged as every tag is read, in the note's words or its properties. */
class StudyDeckTest {
    // The fourth review of 2026-12-20: a regex of its own took a link's heading (`[[Decks#Flashcards]]`) and any
    // `- flashcards` line for the deck's tag.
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

        assertEquals(
            expected = listOf(true, true, true, true, false, false, false, false),
            actual = texts.map { StudyDeck.isTagged(text = it) }
        )
    }

    // The editor holds a note's properties apart: given back their delimiters, they tag a deck as a note's do.
    @Test
    fun `the editor's properties tag a deck as the whole note's do`() {
        val properties =
            listOf("tags: [flashcards]", "tags:\n  - flashcards", "aliases: [flashcards]", "")

        val tagged = properties.map {
            StudyDeck.isTagged(text = FrontmatterBlocks.headerOf(properties = it) + "Q::A")
        }

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = tagged
        )
    }
}
