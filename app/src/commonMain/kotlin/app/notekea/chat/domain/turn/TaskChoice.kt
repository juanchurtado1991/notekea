package app.notekea.chat.domain.turn

import app.notekea.chat.domain.writing.ClipAsked

sealed interface TaskChoice {
    data object Web : TaskChoice

    data class Clip(val asked: ClipAsked) : TaskChoice
}
