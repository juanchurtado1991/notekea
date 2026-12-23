package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.core.domain.time.CalendarDate

/**
 * Corrects a task's due day: today, which the person never gave, is dropped, and a past day named without its year
 * moves to the next one; any other day stands.
 */
internal object UnaskedDue {
    /**
     * [steps] with no due [today] on a task when the request's [time] words name no day, and a past day those words
     * name without its year moved to the next one.
     */
    fun of(steps: List<PlannedStep>, time: String, today: CalendarDate?): List<PlannedStep> {
        if (today == null) return steps

        if (time.isNotEmpty()) {
            return steps.map { comingOf(it, time, today) }
        }

        return steps.map { step ->
            val isUnasked = step.kind == ActionKind.ADD_TASK && step[ActionField.DUE] == today.iso
            if (isUnasked) step.copy(fields = step.fields - ActionField.DUE) else step
        }
    }

    // The month and the year are looked for in the words that name the day, not in the rest of the request.
    private fun comingOf(step: PlannedStep, time: String, today: CalendarDate): PlannedStep {
        if (step.kind != ActionKind.ADD_TASK) return step

        val due = step[ActionField.DUE]?.let { DatePhrases.of(it, today) } ?: return step
        val coming = YearlessDay.ahead(due, time, today)

        return if (coming == due) step else step.copy(fields = step.fields + (ActionField.DUE to coming.iso))
    }
}
