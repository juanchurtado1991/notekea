package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionStep

sealed interface ChatEffect {
    data class Reveal(val note: RelativePath, val range: IntRange) : ChatEffect

    data object OpenModelSettings : ChatEffect

    data class Open(val note: RelativePath) : ChatEffect

    data class Show(val step: ActionStep) : ChatEffect
}
