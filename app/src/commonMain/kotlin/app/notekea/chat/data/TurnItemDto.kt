package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

/**
 * One item of a turn as the history keeps it, told apart by [type]: a call ([name], [target]), what was
 * said ([text], [sources], [pages]) or a proposal ([changes], [outcome], [problem], [isAnswered]).
 */
@GhostSerialization
data class TurnItemDto(
    val type: String,
    val name: String = "",
    val target: String = "",
    val isChange: Boolean = false,
    val text: String = "",
    val outcome: String? = null,
    val problem: String? = null,
    val sources: List<AnswerSourceDto> = emptyList(),
    val pages: List<ReadPageDto> = emptyList(),
    val changes: List<ProposedChangeDto> = emptyList(),
    val isAnswered: Boolean = false
)
