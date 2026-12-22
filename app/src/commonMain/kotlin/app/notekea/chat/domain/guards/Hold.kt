package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall

/**
 * A call held back: what the model is [told] in its place, after the [reads] the loop makes itself. When it
 * [isForGood], its tool is offered no more unless a rule asks for it; when the turn [mustAsk], only the question is.
 * What the check [worked] out is given to the turn.
 */
internal class Hold(
    val told: String,
    val reads: List<ToolCall> = emptyList(),
    val isForGood: Boolean = false,
    val mustAsk: Boolean = false,
    val worked: String? = null,
    // Told in place of [told] when only the first of the [reads], so many, could be made.
    private val toldShort: (made: Int) -> String = { told }
) {
    fun toldAfter(made: Int): String = if (made < reads.size) toldShort(made) else told
}
