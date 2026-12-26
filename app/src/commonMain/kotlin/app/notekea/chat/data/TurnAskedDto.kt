package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

/**
 * A question back as the history keeps it: its [options], what each stands for ([choices]), the words one can be
 * [remembered] by, and the parts of the task it is of ([said] to [after]).
 */
@GhostSerialization
data class TurnAskedDto(
    val said: String,
    val kept: String? = null,
    val pages: List<String> = emptyList(),
    val after: List<TaskPartDto> = emptyList(),
    val options: List<String> = emptyList(),
    val choices: List<ChosenDto> = emptyList(),
    val remembered: String? = null
)
