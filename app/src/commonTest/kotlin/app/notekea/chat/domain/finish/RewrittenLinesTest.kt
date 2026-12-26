package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change of a line goes with a rewrite of its note only when the rewrite still writes the line. */
class RewrittenLinesTest {
    private val trip = RelativePath("Trip.md")
    private val body = "The train leaves at nine.\n\n- [ ] Buy the tickets"

    private fun rewrite(text: String) = ActionStep(
        ActionKind.REWRITE_NOTE,
        listOf(trip),
        line = body,
        content = listOf(NoteDraft(trip, text))
    )

    private val change = ActionStep(
        ActionKind.CHANGE_LINE,
        listOf(trip),
        line = "The train leaves at nine.",
        text = "The train leaves at ten."
    )

    private val tick = ActionStep(ActionKind.COMPLETE_TASK, listOf(trip), text = "Buy the tickets")

    private val reworded = rewrite("Departure by rail: early morning.\n\n- [ ] Get both passes")

    @Test
    fun `a change of a line the rewrite reworded is left out`() {
        assertEquals(
            listOf<ActionProblem?>(
                ActionProblem.UnknownLine("The train leaves at nine."),
                ActionProblem.UnknownTask("Buy the tickets")
            ),
            listOf(change, tick).map { RewrittenLines.problemOf(it, listOf(reworded)) }
        )
    }

    @Test
    fun `a rewrite that rewords a line changed before it is the one left out`() {
        assertEquals(
            listOf<ActionProblem?>(ActionProblem.NotKept, ActionProblem.NotKept),
            listOf(change, tick).map { RewrittenLines.problemOf(reworded, listOf(it)) }
        )
    }

    @Test
    fun `a line kept only under another heading is not the one changed`() {
        val week = "# Lunedì\n- [ ] Acqua\n# Venerdì\n- [ ] Acqua"
        val friday = listOf(ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE, ActionKind.COMPLETE_TASK).map { kind ->
            val isTask = kind == ActionKind.COMPLETE_TASK
            val text = if (isTask) "Acqua" else "Acqua alle 9"
            ActionStep(kind, listOf(trip), text = text, line = "- [ ] Acqua", section = "Venerdì")
        }

        val rewritten = rewrite("# Lunedì\n- [ ] Acqua\n# Venerdì\nNiente").copy(line = week)

        assertEquals(
            List(3) { ActionProblem.NotKept },
            friday.map { RewrittenLines.problemOf(rewritten, listOf(it)) }
        )
    }

    @Test
    fun `both go when the line is kept, or is one the plan adds`() {
        val kept = rewrite("# Trip\n\n- The train leaves at nine.\n- [ ] Buy the tickets")
        val added = change.copy(line = "Pack the tent")

        assertEquals(
            listOf<ActionProblem?>(null, null, null, null),
            listOf(
                RewrittenLines.problemOf(change, listOf(kept)),
                RewrittenLines.problemOf(tick, listOf(kept)),
                RewrittenLines.problemOf(kept, listOf(change, tick)),
                RewrittenLines.problemOf(added, listOf(reworded))
            )
        )
    }
}
