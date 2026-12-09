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
        question = "cuántas notas tengo?",
        scope = ChatScope.VAULT,
        outcome = TurnOutcome.ANSWERED,
        items = emptyList(),
        scopeName = null,
        feedback = feedback
    )

    @Test
    fun `a turn's thumbs and what was expected are read back from the history`() {
        val kept = listOf(
            turn(
                feedback = AnswerFeedback(
                    isGood = false,
                    expected = FeedbackExpected.NOT_UNDERSTOOD
                )
            ),
            turn(feedback = AnswerFeedback(isGood = true)),
            turn(feedback = null)
        )

        val read = ChatHistoryMappers.toDomain(
            dto = ChatHistoryMappers.toDto(conversation = Conversation(turns = kept))
        )

        assertEquals(
            expected = kept.map { it.feedback },
            actual = read.turns.map { it.feedback }
        )
    }
}
