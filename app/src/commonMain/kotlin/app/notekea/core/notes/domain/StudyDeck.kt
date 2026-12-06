package app.notekea.core.notes.domain

/** A note that holds study cards: one tagged as a deck, as Obsidian's Spaced Repetition plugin tags them. */
object StudyDeck {
    /** The deck's tag, without its `#`. */
    const val TAG = "flashcards"

    fun isDeck(note: NoteEntry): Boolean = note.hasTag(tag = TAG)
}
