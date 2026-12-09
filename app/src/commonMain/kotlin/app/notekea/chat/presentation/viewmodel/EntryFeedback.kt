package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent

/**
 * An entry with the person's thumbs on it (the same thumb again takes it back, and only a thumbs down expects), and
 * the offer to keep what the web said answered.
 */
internal object EntryFeedback {
    /** [intent], when it is the thumbs or what was expected, put on its entry by [update] and [keep]t at once. */
    fun on(intent: ChatIntent, update: (Long, (ChatEntry) -> ChatEntry) -> Unit, keep: () -> Unit) {
        when (intent) {
            is ChatIntent.OnFeedback -> {
                update(intent.id) { rated(entry = it, isGood = intent.isGood) }
            }

            is ChatIntent.OnFeedbackExpected -> {
                update(intent.id) { entry -> expected(entry = entry, expected = intent.expected) }
            }

            is ChatIntent.OnWebSaveClose -> {
                update(intent.id) { it.copy(isSaveOffered = false) }
            }

            else -> {
                return
            }
        }

        keep()
    }

    /**
     * Whether [entry] can be judged: finished, not failed (it has Retry), kept in the history, and not waiting on the
     * person (a card before Do it, a question back with its answers to choose).
     */
    fun isJudged(entry: ChatEntry): Boolean {
        val isWaiting = entry.action?.status == ActionStatus.PROPOSED || entry.options.isNotEmpty()

        return !entry.isAnswering &&
            entry.outcome != TurnOutcome.FAILED &&
            entry.isKept &&
            !isWaiting
    }

    fun rated(entry: ChatEntry, isGood: Boolean): ChatEntry {
        val isTakenBack = entry.feedback?.isGood == isGood
        val feedback = if (isTakenBack) null else AnswerFeedback(isGood = isGood)
        return entry.copy(feedback = feedback)
    }

    fun expected(entry: ChatEntry, expected: FeedbackExpected): ChatEntry {
        val bad = entry.feedback?.takeUnless { it.isGood } ?: return entry
        return entry.copy(feedback = bad.copy(expected = expected))
    }
}
