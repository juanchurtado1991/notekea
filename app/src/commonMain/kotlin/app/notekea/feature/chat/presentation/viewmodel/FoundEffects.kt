package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.presentation.model.ChatEffect

internal fun foundEffectOf(row: FoundRow): ChatEffect = row.line?.let {
    ChatEffect.Reveal(row.note, it..it)
} ?: ChatEffect.Open(row.note)
