package app.notekea.core.notes.domain

/** A note that holds study cards: one tagged as a deck, as Obsidian's Spaced Repetition plugin tags them. */
object StudyDeck {
    /** The deck's tag, without its `#`. */
    const val TAG = "flashcards"

    // The tag in the text in any case ("#Flashcards"), or among the note's properties ("tags: [flashcards]",
    // "- flashcards"): a deck tagged there had no cards (the code review of 2026-11-13).
    private val TAGGED = Regex(
        pattern = "#$TAG\\b|^\\s*(tags:.*|-\\s*)\\b$TAG\\b",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun isDeck(note: NoteEntry): Boolean = note.hasTag(tag = TAG)

    /** Whether a note's [text], its properties with it, tags it as a deck. */
    fun isTagged(text: String): Boolean = TAGGED.containsMatchIn(input = text)
}
