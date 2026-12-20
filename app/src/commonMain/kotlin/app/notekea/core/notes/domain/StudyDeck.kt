package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks

/** A note that holds study cards: one tagged as a deck, as Obsidian's Spaced Repetition plugin tags them. */
object StudyDeck {
    /** The deck's tag, without its `#`. */
    const val TAG = "flashcards"

    // The tag in the text in any case ("#Flashcards"), or among the note's properties ("tags: [flashcards]",
    // "- flashcards"): a deck is tagged there too.
    private val TAGGED = Regex(
        pattern = "${MarkdownSyntax.TAG_MARK}$TAG\\b|" +
            "^\\s*(tags:.*|${FrontmatterBlocks.LIST_ITEM_PATTERN})\\b$TAG\\b",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun isDeck(note: NoteEntry): Boolean = note.hasTag(tag = TAG)

    /** Whether a note's [text], its properties with it, tags it as a deck. */
    fun isTagged(text: String): Boolean = TAGGED.containsMatchIn(input = text)
}
