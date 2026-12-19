package app.notekea.chat.domain.turn

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.context.FittedContext
import app.notekea.chat.domain.finish.AgentFinalAnswer

/** One entry of what a turn found: the [text] the model is shown, and its [origin]. */
internal class Found(
    val text: String,
    val origin: FoundOrigin
) {
    /** Whether it is something the turn looked up, not a line of the loop's own. */
    val isResult: Boolean get() = origin.isResult ?: isResultText(text = text)

    /** Whether it is written as the loop's own note, in brackets, which backs no figure. */
    val isBracketed: Boolean get() = origin.isBracketed ?: text.startsWith(prefix = BRACKET)

    companion object {
        private const val BRACKET = "("

        // A text opening with a bracket is the loop's line, unless it is the parts kept aside or a result shown again.
        private val KEPT = listOf(ContextBudget.RECALLED, AgentFinalAnswer.SHOWN_AGAIN)

        private fun isResultText(text: String): Boolean =
            KEPT.any { text.startsWith(prefix = it) } || !text.startsWith(prefix = BRACKET)

        /** The texts of [entries], as the model is shown them. */
        fun textsOf(entries: List<Found>): List<String> = entries.map { it.text }

        /**
         * [fitted], the fit of [entries]' texts, typed: the lines the budget put before the entries kept, then each
         * kept entry as it was, or as cut when the budget cut it.
         */
        fun fittedOf(fitted: FittedContext, entries: List<Found>): List<Found> {
            val kept = entries.drop(n = fitted.dropped)
            val lead = fitted.entries.size - kept.size
            val origins = listOf(FoundOrigin.DROPPED, FoundOrigin.KEPT_ASIDE)

            val leading = fitted
                .entries
                .take(n = lead)
                .zip(other = origins) { text, origin -> Found(text, origin) }

            val typed = fitted
                .entries
                .drop(n = lead)
                .zip(other = kept) { text, entry ->
                    if (text == entry.text) entry else Found(text = text, origin = FoundOrigin.CUT)
                }

            return leading + typed
        }
    }
}
