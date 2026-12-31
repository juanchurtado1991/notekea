package app.notekea.feature.chat.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredTurnItem(
    val type: String,
    val name: String = "",
    val target: String = "",
    val isChange: Boolean = false,
    val text: String = "",
    val outcome: String? = null,
    val problem: String? = null,
    val sources: List<StoredAnswerSource> = emptyList(),
    val pages: List<StoredReadPage> = emptyList(),
    val changes: List<StoredProposedChange> = emptyList(),
    val unbacked: List<String> = emptyList(),
    val webProblem: String? = null,
    val isBeside: Boolean = false,
    val assumed: List<String> = emptyList(),
    val isCut: Boolean = false,
    val readInPart: List<String> = emptyList()
)
