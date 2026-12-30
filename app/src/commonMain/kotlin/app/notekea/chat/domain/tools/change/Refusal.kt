package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind

data class Refusal(
    val said: String,
    val dropped: ActionKind? = null,
    val isOnce: Boolean = false
)
