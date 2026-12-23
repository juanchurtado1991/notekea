package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * Cards studied by folder: a card is in the deck of its note's top-level
 * folder, so a folder's subfolders study with it, and the notes at the vault's root make a deck of their own.
 */
object StudyDecks {
    /** A deck for every folder with cards, by name and the root last, each with how many of [due] are its. */
    fun of(due: List<StudyCard>, cards: List<StudyCard>): List<FolderDeck> {
        val counts = due.groupingBy { it.note.topFolder }.eachCount()

        return cards
            .map { it.note.topFolder }
            .distinct()
            .sortedWith(compareBy({ it.isRoot }, { nameKeyOf(it.value) }))
            .map {
                FolderDeck(
                    it,
                    counts[it] ?: 0
                )
            }
    }

    /** The cards of [deck], or all of them with none chosen. */
    fun inDeck(cards: List<StudyCard>, deck: RelativePath?): List<StudyCard> = if (deck == null) {
        cards
    } else {
        cards.filter { it.note.topFolder == deck }
    }
}
