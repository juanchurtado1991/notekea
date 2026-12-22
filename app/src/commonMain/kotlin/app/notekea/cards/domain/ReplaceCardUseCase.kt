package app.notekea.cards.domain

import app.notekea.core.notes.domain.NoteContentStore

/**
 * A hard card replaced in its note by the wording the user chose ([RewriteCardUseCase]): it starts again as a new
 * card. The card is looked for again by its question and answer when its note changed since it was read; one gone is
 * skipped.
 */
class ReplaceCardUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        card: StudyCard,
        with: ProposedCard
    ): AnsweredCard? = changeCard(noteContentStore, vaultPath, card) { text, found ->
        val content = CardFormat.replaced(text, found, with)
        content to CardFormat.cardsOf(card.note, content).firstOrNull { it.line == found.line }
    }
}
