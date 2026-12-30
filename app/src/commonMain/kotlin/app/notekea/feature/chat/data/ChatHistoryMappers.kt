package app.notekea.feature.chat.data

import app.notekea.feature.chat.domain.AnswerFeedback
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.FeedbackExpected
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.conversation.Conversation
import app.notekea.feature.chat.domain.conversation.TurnItem

internal object ChatHistoryMappers {
    fun toStored(conversation: Conversation): StoredChatHistory = StoredChatHistory(
        turns = conversation.turns.map { turn ->
            StoredChatTurn(
                turn.question,
                turn.scope.name,
                turn.scopeName,
                turn.outcome.name,
                items = turn.items.map { TurnItemMappers.toStored(it) },
                feedback = turn.feedback?.let {
                    if (it.isGood) GOOD else BAD
                },
                expected = turn.feedback?.expected?.name,
                asked = turn.asked?.let { TurnAskedMappers.toStored(it) }
            )
        },
        summary = conversation.summary,
        compacted = conversation.compacted
    )

    fun toDomain(stored: StoredChatHistory): Conversation = Conversation(
        stored.turns.map { turn ->
            val said = ChatTurn.saidOf(TurnItem.Text(turn.answer, turn.sources.map { TurnItemMappers.sourceOf(it) }))

            ChatTurn(
                turn.question,
                ChatScope.entries.firstOrNull { it.name == turn.scope } ?: ChatScope.VAULT,
                TurnOutcome.entries.firstOrNull {
                    it.name == turn.outcome
                } ?: TurnOutcome.ANSWERED,
                turn.items.mapNotNull { TurnItemMappers.toDomain(it) } + said,
                turn.scopeName,
                feedbackOf(turn),
                turn.asked?.let { TurnAskedMappers.toDomain(it) }
            )
        },
        stored.summary,
        stored.compacted.coerceIn(0, stored.turns.size)
    )

    private fun feedbackOf(stored: StoredChatTurn): AnswerFeedback? {
        val isGood = when (stored.feedback) {
            GOOD -> true
            BAD -> false
            else -> return null
        }

        val expected = FeedbackExpected.entries.firstOrNull { it.name == stored.expected }
        return AnswerFeedback(isGood, expected)
    }

    private const val GOOD = "good"
    private const val BAD = "bad"
}
