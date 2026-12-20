package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader

/** A note that holds study cards: one tagged as a deck, as Obsidian's Spaced Repetition plugin tags them. */
object StudyDeck {
    /** The deck's tag, without its `#`. */
    const val TAG = "flashcards"

    fun isDeck(note: NoteEntry): Boolean = note.hasTag(tag = TAG)

    /**
     * Whether a note's [text] tags it as a deck, or a tag nested under it, in its words or its properties, read as
     * every tag is read: `[[Decks#Flashcards]]` is a link, no tag.
     */
    fun isTagged(text: String): Boolean {
        val document = NoteDocument.fromText(text = text)

        val tags = FrontmatterReader().metadataOf(header = document.header).tags +
            TextTagFinder().tags(lines = document.body.lineSequence())

        return tags.any { MarkdownSyntax.isTagUnder(name = it, wanted = TAG) }
    }
}
