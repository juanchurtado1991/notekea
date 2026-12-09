package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.presentation.model.ChatEffect

/** What a click on a cited source shows: its passage, or the note itself when the answer read it whole. */
internal object SourceShown {
    fun of(source: AnswerSource): ChatEffect = if (source.range.isEmpty()) {
        ChatEffect.Open(note = source.note)
    } else {
        ChatEffect.Reveal(note = source.note, range = source.range)
    }
}
