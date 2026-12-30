package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.presentation.model.ChatEffect

internal fun foundEffectOf(row: FoundRow): ChatEffect = row.line?.let {
    ChatEffect.Reveal(row.note, it..it)
} ?: ChatEffect.Open(row.note)
