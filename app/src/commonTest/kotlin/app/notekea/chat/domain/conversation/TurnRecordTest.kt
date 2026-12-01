package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the record of a turn tells the model of a change that was not done. */
class TurnRecordTest {
    private fun failed(problem: String?) = ChatTurn(
        question = "tag Dune with scifi",
        scope = ChatScope.VAULT,
        outcome = TurnOutcome.ACTED,
        items = listOf(
            TurnItem.Proposal(
                changes = emptyList(),
                outcome = ProposalOutcome.FAILED,
                problem = problem
            )
        ),
        scopeName = null
    )

    // The code review of 2026-12-01: a change that failed with no problem said was recorded "It was not done: null.".
    @Test
    fun `a change not done says why when it is known, and nothing in its place when it is not`() {
        assertEquals(
            expected = listOf(
                "I looked nothing up. It was not done. No note was written or changed.",
                "I looked nothing up. It was not done: the note is gone. No note was written or changed."
            ),
            actual = listOf(null, "the note is gone").map {
                TurnRecord.of(turn = failed(problem = it))?.substringAfter(delimiter = "\n")
            }
        )
    }
}
