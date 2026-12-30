package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.tools.ToolCall

internal class Hold(
    val told: String,
    val reads: List<ToolCall> = emptyList(),
    val worked: String? = null
)
