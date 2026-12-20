package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * Cards studied by folder (the developer's choice of 2026-12-14): a card is in the deck of its note's top-level
 * folder, so a folder's subfolders study with it, and the notes at the vault's root make a deck of their own.
 */
object StudyDecks {
    /** The deck [note]'s cards are in: its top-level folder, or the root. */
    fun folderOf(note: RelativePath): RelativePath {
        val top = note.value.substringBefore(
            delimiter = RelativePath.SEPARATOR,
            missingDelimiterValue = ""
        )

        return if (top.isEmpty()) RelativePath.ROOT else RelativePath(value = top)
    }

    /** A deck for every folder with cards, by name and the root last, each with how many of [due] are its. */
    fun of(due: List<StudyCard>, cards: List<StudyCard>): List<FolderDeck> {
        val counts = due.groupingBy { folderOf(note = it.note) }.eachCount()

        return cards
            .map { folderOf(note = it.note) }
            .distinct()
            .sortedWith(compareBy({ it.isRoot }, { it.value.lowercase() }))
            .map {
                FolderDeck(
                    folder = it,
                    due = counts[it] ?: 0
                )
            }
    }

    /** The cards of [deck], or all of them with none chosen. */
    fun inDeck(cards: List<StudyCard>, deck: RelativePath?): List<StudyCard> = if (deck == null) {
        cards
    } else {
        cards.filter {
            folderOf(note = it.note) == deck
        }
    }
}
