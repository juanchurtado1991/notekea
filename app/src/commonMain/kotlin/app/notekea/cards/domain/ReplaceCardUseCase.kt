package app.notekea.cards.domain

import app.notekea.core.notes.domain.NoteContentStore

class ReplaceCardUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        card: StudyCard,
        with: ProposedCard
    ): StudyCard? = changeCard(noteContentStore, vaultPath, card) { text, found ->
        val content = CardFormat.replaced(text, found, with)
        content to CardFormat.cardsOf(card.note, content).firstOrNull { it.line == found.line }
    }
}
