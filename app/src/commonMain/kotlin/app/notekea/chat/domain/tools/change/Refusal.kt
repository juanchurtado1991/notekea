package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind

/**
 * Why a change is not added, as the model is told ([said]): whether it sends the model to ask the person, the changes
 * [dropped] from the proposal with it, and whether it is told once, so the same change asked again is added.
 */
data class Refusal(
    val said: String,
    val isAsking: Boolean = false,
    val dropped: ActionKind? = null,
    val isOnce: Boolean = false
)
