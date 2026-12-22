package app.notekea.cards.domain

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
    ): AnsweredCard? = changeCard(noteContentStore, vaultPath, card) { text, found ->
        val scheduled = CardSchedule.after(found, answer, today)
        CardFormat.scheduled(text, scheduled) to scheduled
    }
}
