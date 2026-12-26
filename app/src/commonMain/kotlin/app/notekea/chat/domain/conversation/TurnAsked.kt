package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask

/**
 * What a turn's next message goes on with, kept with the chat: its [task], with what the person chose so far, and, when
 * it ended asking back, the [options] to choose from, what each stands for ([choices]) and the words the one chosen can
 * be [remembered] by.
 */
data class TurnAsked(
    val task: TurnTask,
    val options: List<String> = emptyList(),
    val choices: Map<String, Chosen> = emptyMap(),
    val remembered: String? = null
)
