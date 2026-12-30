package app.notekea.chat.data

import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.TurnItem

/** A [Conversation] to and from what the history file holds. */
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
            // A history written before the items (version 1) holds only what was said.
            val said = ChatTurn.saidOf(
                TurnItem.Text(
                    turn.answer,
                    turn.sources.map { TurnItemMappers.sourceOf(it) }
                )
            )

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

    // The thumbs as written; an unknown expectation is read as none.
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
