package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notes a turn worked on, which a follow-up's "that note" may mean. */
class TurnNotesTest {
    private val cited = AnswerSource(
        number = 1,
        note = RelativePath(value = "Recipes/Arepas.md"),
        headingPath = emptyList(),
        range = 0..10,
        text = "Arepas"
    )

    private fun turn(outcome: ProposalOutcome) = ChatTurn(
        question = "write a weekly menu",
        scope = ChatScope.VAULT,
        outcome = TurnOutcome.ACTED,
        items = listOf(
            TurnItem.Text(text = "Here it is [1].", sources = listOf(cited)),
            TurnItem.Proposal(
                changes = listOf(
                    ProposedChange(
                        kind = ActionKind.CREATE_NOTE,
                        notes = emptyList(),
                        start = "",
                        title = "Menu"
                    ),
                    ProposedChange(
                        kind = ActionKind.CREATE_CHART,
                        notes = listOf(RelativePath(value = "Menu flow.canvas")),
                        start = "",
                        title = "Menu flow"
                    ),
                    ProposedChange(
                        kind = ActionKind.REWRITE_NOTE,
                        notes = listOf(RelativePath(value = "Home/Shopping.md")),
                        start = "",
                        title = null
                    )
                ),
                outcome = outcome,
                problem = null
            )
        ),
        scopeName = null
    )

    @Test
    fun `changed notes first, a chart by its file, then cited ones, a change not made names none`() {
        assertEquals(
            expected = listOf("Menu", "Menu flow.canvas", "Home/Shopping", "Recipes/Arepas") to
                listOf("Recipes/Arepas"),
            actual = TurnNotes.of(turn = turn(ProposalOutcome.DONE)) to
                TurnNotes.of(turn = turn(ProposalOutcome.CANCELLED))
        )
    }
}
