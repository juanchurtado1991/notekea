package app.notekea.cards.domain

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.StudyDeck

/** Every card of the vault (4.6): those of its decks ([StudyDeck.isDeck]), read whole so their lines are the file's. */
class ReadDeckUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): List<StudyCard> = notes
        .filter { StudyDeck.isDeck(note = it) }
        .flatMap { note ->
            val text = noteContentStore.read(vaultPath = vaultPath, path = note.file.path).orEmpty()
            CardFormat.cardsOf(note = note.file.path, text = text)
        }
}
