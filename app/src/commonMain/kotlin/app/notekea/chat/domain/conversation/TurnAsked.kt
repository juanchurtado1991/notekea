package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask

data class TurnAsked(
    val task: TurnTask,
    val options: List<String> = emptyList(),
    val choices: Map<String, Chosen> = emptyMap(),
    val remembered: String? = null
)
