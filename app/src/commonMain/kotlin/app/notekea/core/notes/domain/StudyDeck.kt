package app.notekea.core.notes.domain

/** A note that holds study cards: one tagged as a deck, as Obsidian's Spaced Repetition plugin tags them. */
object StudyDeck {
    /** The deck's tag, without its `#`. */
    const val TAG = "flashcards"

    // The tag itself or a deck under it (`flashcards/spanish`), never another tag that starts the same
    // (`flashcards-old`): that one and any body bullet starting "- Flashcards" made a deck (code review of 2026-12-11).
    private const val NAME = "(?<![\\w/-])$TAG(?![\\w-])"

    // The tag in the text in any case ("#Flashcards"), or among the note's properties, on the `tags:` line or in the
    // list under it: a deck tagged there had no cards (the code review of 2026-11-13).
    private val TAGGED = Regex(
        pattern = "#$TAG(?![\\w-])" +
            "|^[ \\t]*tags?:[^\\n]*$NAME" +
            "|^[ \\t]*tags?:[ \\t]*\\r?\\n(?:[ \\t]*-[^\\n]*\\n)*?[ \\t]*-[ \\t]*[\"']?$NAME",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun isDeck(note: NoteEntry): Boolean = note.hasTag(tag = TAG)

    /** Whether a note's [text], its properties with it, tags it as a deck. */
    fun isTagged(text: String): Boolean = TAGGED.containsMatchIn(input = text)
}
