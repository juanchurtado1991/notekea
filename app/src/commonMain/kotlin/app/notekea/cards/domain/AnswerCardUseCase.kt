package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteContentStore

/**
 * Records how well [StudyCard] was remembered: its next date written in its note as the Spaced Repetition plugin writes
 * it. A changed note is searched by question and answer; a card gone from its note is skipped.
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
