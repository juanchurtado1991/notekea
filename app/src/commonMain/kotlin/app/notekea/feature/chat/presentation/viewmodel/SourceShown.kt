package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.presentation.model.ChatEffect

internal object SourceShown {
    fun of(source: AnswerSource): ChatEffect = if (source.range.isEmpty()) {
        ChatEffect.Open(source.note)
    } else {
        ChatEffect.Reveal(source.note, source.range)
    }
}
