package app.notekea.chat.data

import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import kotlin.test.Test
import kotlin.test.assertEquals

/** The thumbs are kept with their turn in the vault's chat history, and read back as they were. */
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
            turn(
                AnswerFeedback(
                    false,
                    FeedbackExpected.NOT_UNDERSTOOD
                )
            ),
            turn(AnswerFeedback(true)),
            turn(null)
        )

        val read = ChatHistoryMappers.toDomain(
            ChatHistoryMappers.toStored(Conversation(kept))
        )

        assertEquals(
            kept.map { it.feedback },
            read.turns.map { it.feedback }
        )
    }
}
