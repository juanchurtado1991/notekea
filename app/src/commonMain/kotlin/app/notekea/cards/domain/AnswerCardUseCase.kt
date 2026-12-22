package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteContentStore

/**
 * Records how well [StudyCard] was remembered (4.6): its next date written in its note as the Spaced Repetition plugin
 * writes it. The card is looked for again by its question and answer when its note changed since it was read; a card
 * gone from its note is only skipped.
 */
class AnswerCardUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        card: StudyCard,
        answer: CardAnswer,
        today: CalendarDate
    ): AnsweredCard? {
        val text = noteContentStore.read(vaultPath, card.note) ?: return null

        val found = CardFormat.located(text, card) ?: return null

        val scheduled = CardSchedule.after(found, answer, today)

        val written = noteContentStore.write(
            vaultPath,
            card.note,
            CardFormat.scheduled(text, scheduled)
        )

        if (written is Outcome.Failure) return null

        return AnsweredCard(scheduled, text)
    }
}
