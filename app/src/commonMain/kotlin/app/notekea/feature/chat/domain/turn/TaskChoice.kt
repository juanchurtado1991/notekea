package app.notekea.feature.chat.domain.turn

import app.notekea.feature.chat.domain.writing.ClipAsked

sealed interface TaskChoice {
    data object Web : TaskChoice

    data class Clip(val asked: ClipAsked) : TaskChoice
}
