package app.notekea.chat.domain.turn

import app.notekea.chat.domain.writing.ClipAsked

/** What the person chose with a button of the chat, or by saying yes to it. */
sealed interface TaskChoice {
    /** The web's offer. */
    data object Web : TaskChoice

    /** Which pages to clip, of a page that links others. */
    data class Clip(val asked: ClipAsked) : TaskChoice
}
