package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.turn.TurnState

internal object WaitingChanges {
    private val checkPlan = CheckPlanUseCase()

    fun heldOf(state: TurnState): String? {
        val waiting = WaitingChange.allOf(state.context.waiting)
        if (waiting.isEmpty()) return null

        val changes = changesOf(state)?.let { WaitingChange.allOf(it) } ?: return null

        val lost = waiting
            .groupBy { it.place }
            .flatMap { (place, asked) -> lostOf(asked, changes.filter { it.place == place }) }

        if (lost.isEmpty()) return null

        return "(Not done: the card this one replaces also holds ${WaitingChange.toldOf(lost)}. " +
            "Add it too, unless the newest message takes it back; then call ${ProposeTool.NAME}.)"
    }

    private fun changesOf(state: TurnState): List<ActionStep>? = checkPlan(
        state.turn.work.changes,
        state.turn.notes,
        state.turn.openNote,
        state.turn.web.pagesRead,
        state.turn.charts
    ).valueOrNull()

    // A change that is new at a place is the one there it is most like, corrected; alike in nothing, it is another.
    private fun lostOf(asked: List<WaitingChange>, there: List<WaitingChange>): List<WaitingChange> =
        (there - asked.toSet()).fold(asked - there.toSet()) { missing, corrected ->
            val nearest = missing.maxByOrNull { it.likenessTo(corrected) }
            missing - listOfNotNull(nearest?.takeIf { it.isOneOfItsPlace || it.likenessTo(corrected) > 0 }).toSet()
        }
}
