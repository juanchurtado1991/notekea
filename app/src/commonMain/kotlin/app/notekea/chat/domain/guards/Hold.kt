package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall

internal class Hold(
    val told: String,
    val reads: List<ToolCall> = emptyList(),
    val worked: String? = null
)
