package app.notekea.feature.chat.domain.turn

import app.notekea.feature.chat.domain.context.FittedContext
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolResult

internal class Found(
    val result: ToolResult,
    val origin: FoundOrigin,
    val call: ToolCall? = null
) {
    constructor(text: String, origin: FoundOrigin, call: ToolCall? = null) : this(ToolResult(text), origin, call)

    val text: String get() = result.forModel

    val own: String get() = result.own

    val isResult: Boolean get() = origin.isResult

    fun isOf(tool: String): Boolean = isResult && call?.name == tool

    companion object {
        fun textsOf(entries: List<Found>): List<String> = entries.map { it.text }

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
