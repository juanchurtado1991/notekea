package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind

/**
 * Why a change is not added, as the model is told ([said]): whether it sends the model to ask the person, and the
 * changes [dropped] from the proposal with it.
 */
data class Refusal(
    val said: String,
    val isAsking: Boolean = false,
    val dropped: ActionKind? = null
)
