package app.notekea.feature.chat.data

import app.notekea.feature.chat.domain.AnswerFeedback
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.FeedbackExpected
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.conversation.Conversation
import kotlin.test.Test
import kotlin.test.assertEquals

class FeedbackHistoryTest {
    private fun turn(feedback: AnswerFeedback?) = ChatTurn(
        "cuántas notas tengo?",
        ChatScope.VAULT,
        TurnOutcome.ANSWERED,
        emptyList(),
        null,
        feedback
    )

    @Test
    fun `a turn's thumbs and what was expected are read back from the history`() {
        val kept = listOf(
            turn(AnswerFeedback(false, FeedbackExpected.NOT_UNDERSTOOD)),
            turn(AnswerFeedback(true)),
            turn(null)
        )

        val read = ChatHistoryMappers.toDomain(ChatHistoryMappers.toStored(Conversation(kept)))

        assertEquals(kept.map { it.feedback }, read.turns.map { it.feedback })
    }
}
