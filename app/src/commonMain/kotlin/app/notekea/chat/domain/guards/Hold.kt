package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult

/**
 * A call held back: what the model is [told] in its place, after the [reads] the loop makes itself and before what the
 * check read for it ([given]), which backs the answer as any result does. When it
 * [isForGood], its tool is offered no more unless a rule asks for it; when the turn [mustAsk], only the question is.
 * What the check [worked] out is given to the turn.
 */
internal class Hold(
    val told: String,
    val reads: List<ToolCall> = emptyList(),
    val isForGood: Boolean = false,
    val mustAsk: Boolean = false,
    val worked: String? = null,
    val given: List<ToolResult> = emptyList()
)
