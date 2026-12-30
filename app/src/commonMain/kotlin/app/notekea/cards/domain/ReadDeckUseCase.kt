package app.notekea.cards.domain

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.StudyDeck

class ReadDeckUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(vaultPath: String, notes: Collection<NoteEntry>): List<StudyCard> = notes
        .filter { StudyDeck.isDeck(it) }
        .flatMap { note ->
            val text = noteContentStore.read(vaultPath, note.file.path).orEmpty()
            CardFormat.cardsOf(note.file.path, text)
        }
}
