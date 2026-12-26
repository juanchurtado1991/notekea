package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall

/**
 * A call held back: what the model is [told] in its place, after the [reads] the loop makes itself. What the check
 * [worked] out is given to the turn.
 */
internal class Hold(
    val told: String,
    val reads: List<ToolCall> = emptyList(),
    val worked: String? = null
)
