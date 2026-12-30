package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteContentStore

class AnswerCardUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        card: StudyCard,
        answer: CardAnswer,
        today: CalendarDate
    ): StudyCard? = changeCard(noteContentStore, vaultPath, card) { text, found ->
        val scheduled = CardSchedule.after(found, answer, today)
        CardFormat.scheduled(text, scheduled) to scheduled
    }
}
