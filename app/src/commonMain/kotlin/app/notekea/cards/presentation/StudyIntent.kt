package app.notekea.cards.presentation

import app.notekea.cards.domain.CardAnswer
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

sealed interface StudyIntent {
    data class OnNotesChange(val notes: Collection<NoteEntry>) : StudyIntent

    data class OnShownChange(val isShown: Boolean) : StudyIntent

    data object OnReveal : StudyIntent

    data class OnAnswer(val answer: CardAnswer) : StudyIntent

    data class OnChoose(val index: Int) : StudyIntent

    data object OnNext : StudyIntent

    data object OnRewrite : StudyIntent

    data object OnUseRewrite : StudyIntent

    data object OnKeepCard : StudyIntent

    data class OnDeckChoose(val folder: RelativePath?) : StudyIntent

    data object OnOpenNote : StudyIntent
}
