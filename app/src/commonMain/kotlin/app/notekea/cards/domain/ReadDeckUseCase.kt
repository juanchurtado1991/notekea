package app.notekea.cards.domain

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.StudyDeck

/**
 * Every card of the vault (4.6): those of its decks, notes tagged `flashcards` or a deck under it (`flashcards/math`),
 * read whole so their lines are the file's.
 */
class ReadDeckUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): List<StudyCard> = notes
        // The plugin's decks under the tag were left out, so Study had nothing due (code review of 2026-12-11).
        .filter { StudyDeck.isDeck(note = it) }
        .flatMap { note ->
            val text = noteContentStore.read(vaultPath = vaultPath, path = note.file.path).orEmpty()
            CardFormat.cardsOf(note = note.file.path, text = text)
        }
}
