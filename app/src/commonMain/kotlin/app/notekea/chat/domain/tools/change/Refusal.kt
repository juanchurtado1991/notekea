package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind

/**
 * Why a change is not added, as the model is told ([said]), and the changes [dropped] from the proposal with it.
 */
data class Refusal(
    val said: String,
    val dropped: ActionKind? = null
)
