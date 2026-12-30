package app.notekea.chat.presentation.model

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.RelativePath

sealed interface ChatEffect {
    data class Reveal(val note: RelativePath, val range: IntRange) : ChatEffect

    data object OpenModelSettings : ChatEffect

    data class Open(val note: RelativePath) : ChatEffect

    data class Show(val step: ActionStep) : ChatEffect
}
