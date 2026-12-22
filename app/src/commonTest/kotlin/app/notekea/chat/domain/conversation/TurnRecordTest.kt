package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the record of a turn tells the model: of a change that was not done, and of the attempts it replaced. */
class TurnRecordTest {
    private fun failed(problem: String?) = ChatTurn(
        "tag Dune with scifi",
        ChatScope.VAULT,
        TurnOutcome.ACTED,
        listOf(
            TurnItem.Proposal(
                emptyList(),
                ProposalOutcome.FAILED,
                problem
            )
        ),
        null
    )

    // The code review of 2026-12-01: a change that failed with no problem said was recorded "It was not done: null.".
    @Test
    fun `a change not done says why when it is known, and nothing in its place when it is not`() {
        assertEquals(
            listOf(
                "I looked nothing up. It was not done. No note was written or changed.",
                "I looked nothing up. It was not done: the note is gone. No note was written or changed."
            ),
            listOf(null, "the note is gone").map {
                TurnRecord.of(failed(it))?.substringAfter(delimiter = "\n")
            }
        )
    }

    // Suite 6, batch 21b: a chart's first attempt, replaced in its turn, read back in the next one and drawn again.
    @Test
    fun `a change tried is not among what the turn looked up`() {
        val turn = ChatTurn(
            "haz un diagrama de flujo de la receta de arepas",
            ChatScope.VAULT,
            TurnOutcome.ACTED,
            listOf(
                TurnItem.Call("read", "Recipes/Arepas"),
                TurnItem.Call(
                    "make_chart",
                    "Arepas, Mix -> Cooked?",
                    true
                )
            ),
            null
        )

        assertEquals(
            "I looked up: read Recipes/Arepas. I proposed no change. No note was written or changed.",
            TurnRecord.of(turn)?.substringAfter(delimiter = "\n")
        )
    }
}
