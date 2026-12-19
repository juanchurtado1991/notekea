package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.answer.AnswerSource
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
    fun `changed notes, a chart by its file, and cited ones only when nothing was changed`() {
        assertEquals(
            expected = listOf("Menu", "Menu flow.canvas", "Home/Shopping") to listOf("Recipes/Arepas"),
            actual = TurnNotes.of(turn = turn(ProposalOutcome.DONE)) to
                TurnNotes.of(turn = turn(ProposalOutcome.CANCELLED))
        )
    }

    // The user suite of 2026-12-09: "now format that note" after a summary of Dune rewrote Books/Dune, the note the
    // summary was written from, and took two of its lines.
    @Test
    fun `a note written from another is the new one, never the one it was written from`() {
        val summary = ChatTurn(
            question = "summarize my Dune note in a new note",
            scope = ChatScope.VAULT,
            outcome = TurnOutcome.ACTED,
            items = listOf(
                TurnItem.Text(
                    text = "Done [1].",
                    sources = listOf(cited.copy(note = RelativePath(value = "Books/Dune.md")))
                ),
                TurnItem.Proposal(
                    changes = listOf(
                        ProposedChange(
                            kind = ActionKind.WRITE_FROM_NOTES,
                            notes = listOf(RelativePath(value = "Books/Dune.md")),
                            start = "",
                            title = "Summary of Dune"
                        )
                    ),
                    outcome = ProposalOutcome.DONE,
                    problem = null
                )
            ),
            scopeName = null
        )

        assertEquals(
            expected = listOf("Summary of Dune"),
            actual = TurnNotes.of(turn = summary)
        )
    }

    // Review: a chart drawn from a recipe leaves the recipe meant, and a new note is named as its file is.
    @Test
    fun `a chart keeps the cited note meant, and a new note is named by its file`() {
        fun proposed(change: ProposedChange) = ChatTurn(
            question = "draw it",
            scope = ChatScope.VAULT,
            outcome = TurnOutcome.ACTED,
            items = listOf(
                TurnItem.Text(text = "Done [1].", sources = listOf(cited)),
                TurnItem.Proposal(
                    changes = listOf(change),
                    outcome = ProposalOutcome.DONE,
                    problem = null
                )
            ),
            scopeName = null
        )

        val chart = ProposedChange(
            kind = ActionKind.CREATE_CHART,
            notes = listOf(RelativePath(value = "Arepas flow.canvas")),
            start = "",
            title = "Arepas flow"
        )

        val note = ProposedChange(
            kind = ActionKind.CREATE_NOTE,
            notes = emptyList(),
            start = "",
            title = "Dune: summary"
        )

        assertEquals(
            expected = listOf("Arepas flow.canvas", "Recipes/Arepas") to listOf("Dune summary"),
            actual = TurnNotes.of(turn = proposed(change = chart)) to
                TurnNotes.of(turn = proposed(change = note))
        )
    }

    // Review of #233: "ponle rating 5 a dune", its card still waiting, then "sapiens también", which replaces it.
    @Test
    fun `the properties a proposal sets, its card replaced or not`() {
        val rated = ChatTurn(
            question = "ponle rating 5 a dune",
            scope = ChatScope.VAULT,
            outcome = TurnOutcome.ACTED,
            items = listOf(
                TurnItem.Proposal(
                    changes = listOf(
                        ProposedChange(
                            kind = ActionKind.SET_PROPERTY,
                            notes = listOf(RelativePath(value = "Books/Dune.md")),
                            start = "",
                            title = null,
                            property = "rating"
                        )
                    ),
                    outcome = ProposalOutcome.CANCELLED,
                    problem = null
                )
            ),
            scopeName = null
        )

        assertEquals(
            expected = listOf("rating"),
            actual = TurnNotes.propertiesOf(turn = rated)
        )
    }
}
