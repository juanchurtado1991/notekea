package app.notekea.feature.chat.domain.conversation

import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnTask

data class TurnAsked(
    val task: TurnTask,
    val options: List<String> = emptyList(),
    val choices: Map<String, Chosen> = emptyMap(),
    val remembered: String? = null
)
