package app.notekea.feature.cards.domain.changing

import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.cards.domain.making.ProposedCard
import app.notekea.feature.cards.domain.study.StudyCard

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
