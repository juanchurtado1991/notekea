package app.notekea.feature.chat.domain.tools.work

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.turn.Chosen

class TurnWork {
    val told = ToldOnce()

    val offered = mutableSetOf<Chosen>()

    val settled = mutableSetOf<RelativePath>()

    private val proposed = mutableListOf<PlannedStep>()
    private val dated = mutableMapOf<String, CalendarDate>()

    val days: Map<String, CalendarDate> get() = dated.toMap()

    fun date(phrase: String, day: CalendarDate) {
        dated[phrase] = day
    }

    private val undated = mutableMapOf<PlannedStep, String>()

    val daysLeftOut: List<String> get() = proposed.mapNotNull { undated[it] }.distinct()

    fun leaveOut(day: String, task: PlannedStep) {
        undated[task] = day
    }

    val changes: List<PlannedStep> get() = proposed.toList()

    fun change(step: PlannedStep) {
        proposed += step
    }

    fun replace(earlier: PlannedStep, step: PlannedStep) {
        val at = proposed.indexOf(earlier)
        if (at < 0) proposed += step else proposed[at] = step
    }

    fun remove(isRemoved: (PlannedStep) -> Boolean) {
        proposed.removeAll(isRemoved)
    }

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
