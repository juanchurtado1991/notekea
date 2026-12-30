package app.notekea.feature.cards.domain.study

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.feature.cards.domain.changing.changeCard
import app.notekea.feature.cards.domain.format.CardFormat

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
