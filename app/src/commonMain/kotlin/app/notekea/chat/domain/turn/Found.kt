package app.notekea.chat.domain.turn

import app.notekea.chat.domain.context.FittedContext
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult

/** One entry of what a turn found: the [result] the model is shown, its [origin], and the [call] it came of, if one. */
internal class Found(
    val result: ToolResult,
    val origin: FoundOrigin,
    val call: ToolCall? = null
) {
    constructor(text: String, origin: FoundOrigin, call: ToolCall? = null) : this(ToolResult(text), origin, call)

    val text: String get() = result.forModel

    /** [text] without the lines given of other notes ([ToolResult.beside]). */
    val own: String get() = result.own

    /** Whether it is something the turn looked up, not a line of the loop's own. */
    val isResult: Boolean get() = origin.isResult

    /** Whether it is what a call of [tool] gave back. */
    fun isOf(tool: String): Boolean = isResult && call?.name == tool

    companion object {
        fun textsOf(entries: List<Found>): List<String> = entries.map { it.text }

        /**
         * [fitted], the fit of [entries]' texts, typed: the lines the budget put before the entries kept, then each
         * kept entry with its text as it was, or as the budget cut it.
         */
        fun fittedOf(fitted: FittedContext, entries: List<Found>): List<Found> {
            val kept = entries.drop(fitted.dropped)
            val lead = fitted.entries.size - kept.size
            val origins = listOf(FoundOrigin.DROPPED, FoundOrigin.KEPT_ASIDE)

            val isEmpty = entries
                .take(fitted.dropped)
                .filter { it.isResult }
                .all { it.result.isEmpty }

            val leading = fitted
                .entries
                .take(n = lead)
                .zip(origins) { text, origin -> Found(ToolResult(text, isEmpty), origin) }

            val typed = fitted
                .entries
                .drop(n = lead)
                .zip(kept) { text, entry -> Found(entry.result.copy(text), entry.origin, entry.call) }

            return leading + typed
        }
    }
}
