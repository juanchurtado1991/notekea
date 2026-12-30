package app.notekea.feature.chat.domain.tools.change

import app.notekea.feature.chat.domain.actions.ActionKind

data class Refusal(
    val said: String,
    val dropped: ActionKind? = null,
    val isOnce: Boolean = false
)
