package app.notekea.chat.domain.tools.work

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.Chosen
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath

/** A turn's work: the changes it adds to its proposal, and what it was [told] once. */
class TurnWork {
    val told = ToldOnce()

    /** The lines the model was told of to ask which: an option that is one stands for it. */
    val offered = mutableSetOf<Chosen>()

    /** The notes a line a change names is in, and in none of the others of their name. */
    val settled = mutableSetOf<RelativePath>()

    private val proposed = mutableListOf<PlannedStep>()
    private val dated = mutableMapOf<String, CalendarDate>()

    /** The days the date tool read this turn, by the phrase it was given. */
    val days: Map<String, CalendarDate> get() = dated.toMap()

    fun date(phrase: String, day: CalendarDate) {
        dated[phrase] = day
    }

    private val undated = mutableMapOf<PlannedStep, String>()

    /** The due days left out of the tasks still in the proposal, that the person is told of. */
    val daysLeftOut: List<String> get() = proposed.mapNotNull { undated[it] }.distinct()

    /** Keeps that [task] was added without the due [day] it was called with. */
    fun leaveOut(day: String, task: PlannedStep) {
        undated[task] = day
    }

    /** The changes the turn has added to its proposal, in order: what the card shows when it ends on `propose`. */
    val changes: List<PlannedStep> get() = proposed.toList()

    fun change(step: PlannedStep) {
        proposed += step
    }

    /** [earlier] in the proposal put right by [step], in its place: a change corrected is not added beside it. */
    fun replace(earlier: PlannedStep, step: PlannedStep) {
        val at = proposed.indexOf(earlier)
        if (at < 0) proposed += step else proposed[at] = step
    }

    /** The changes [isRemoved] picks taken out of the proposal whole. */
    fun remove(isRemoved: (PlannedStep) -> Boolean) {
        proposed.removeAll(isRemoved)
    }

    /**
     * The notes [isDropped] picks taken out of the changes; a change left with none goes. A new note's sources are
     * not what it changes: it is kept as it is.
     */
    fun drop(isDropped: (String) -> Boolean) {
        val kept = proposed.mapNotNull { step ->
            if (step.kind == ActionKind.WRITE_FROM_NOTES) return@mapNotNull step

            val notes = step.notes.filterNot(isDropped)
            val isGone = step[ActionField.NOTE]?.let(isDropped) == true

            when {
                isGone -> null
                step.notes.isNotEmpty() && notes.isEmpty() -> null
                else -> step.copy(notes = notes)
            }
        }

        proposed.clear()
        proposed += kept
    }
}
