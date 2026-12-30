package app.notekea.feature.cards.domain.study

import app.notekea.core.notes.domain.cards.StudyDeck
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.cards.domain.format.CardFormat

class ReadDeckUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(vaultPath: String, notes: Collection<NoteEntry>): List<StudyCard> = notes
        .filter { StudyDeck.isDeck(it) }
        .flatMap { note ->
            val text = noteContentStore.read(vaultPath, note.file.path).orEmpty()
            CardFormat.cardsOf(note.file.path, text)
        }
}
