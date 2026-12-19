package app.notekea.chat.domain.turn

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.context.FittedContext
import app.notekea.chat.domain.finish.AgentFinalAnswer

/**
 * Where an entry of what a turn found came from, and so whether it [isResult] (something looked up, not a line of the
 * loop's own) and [isBracketed] (written as the loop's note, which backs no figure); null where its text tells.
 */
internal enum class FoundOrigin(
    val isResult: Boolean?,
    val isBracketed: Boolean?
) {
    /** A tool's result, recall's included: its own notes in brackets ("(no note named …)") count as the loop's. */
    RESULT(isResult = null, isBracketed = null),

    /** What the model is told in place of a call held, or of a show that failed. */
    HELD(isResult = null, isBracketed = null),

    /** The sums of the columns of a table read, worked out by the app for a row added under it. */
    WORKED(isResult = true, isBracketed = false),

    /** A name several notes share, told the first time it is called. */
    SHARED(isResult = false, isBracketed = true),

    /** A call made again, a shared name called again, or a change refused again as it was. */
    MADE_AGAIN(isResult = false, isBracketed = true),

    /** A call that could not be read. */
    UNREAD(isResult = false, isBracketed = true),

    /** A result kept aside and made again, shown whole once more: a result, though its text opens with a bracket. */
    SHOWN_AGAIN(isResult = true, isBracketed = true),

    /** In a fit only: the parts of the dropped results the budget kept, a result opening with a bracket too. */
    KEPT_ASIDE(isResult = true, isBracketed = true),

    /** In a fit only: the line said in place of the dropped results. */
    DROPPED(isResult = false, isBracketed = true),

    /** In a fit only: the newest entry, cut to the room, read as it was cut. */
    CUT(isResult = null, isBracketed = null),

    /** Told to the answer of a turn that tried to change the notes and changed nothing. */
    NO_CHANGE(isResult = true, isBracketed = false)
}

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
