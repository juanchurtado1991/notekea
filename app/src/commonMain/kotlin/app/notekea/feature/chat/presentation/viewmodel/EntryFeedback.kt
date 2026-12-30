package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.AnswerFeedback
import app.notekea.feature.chat.domain.FeedbackExpected
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent

internal object EntryFeedback {
    fun on(
        intent: ChatIntent.FeedbackIntent,
        update: (Long, (ChatEntry) -> ChatEntry) -> Unit,
        keep: () -> Unit
    ) {
        when (intent) {
            is ChatIntent.OnFeedback -> {
                update(intent.id) { rated(it, intent.isGood) }
            }

            is ChatIntent.OnFeedbackExpected -> {
                update(intent.id) { entry -> expected(entry, intent.expected) }
            }

            is ChatIntent.OnWebSaveClose -> {
                update(intent.id) { it.copy(isSaveOffered = false) }
            }
        }

        keep()
    }

    fun isJudged(entry: ChatEntry): Boolean {
        val isWaiting = entry.action?.status == ActionStatus.PROPOSED || entry.options.isNotEmpty()

        return !entry.isAnswering &&
            entry.outcome != TurnOutcome.FAILED &&
            entry.isKept &&
            !isWaiting
    }

    fun rated(entry: ChatEntry, isGood: Boolean): ChatEntry {
        val isTakenBack = entry.feedback?.isGood == isGood
        val feedback = if (isTakenBack) null else AnswerFeedback(isGood)
        return entry.copy(feedback = feedback)
    }

    fun expected(entry: ChatEntry, expected: FeedbackExpected): ChatEntry {
        val bad = entry.feedback?.takeUnless { it.isGood } ?: return entry
        return entry.copy(feedback = bad.copy(expected = expected))
    }
}
