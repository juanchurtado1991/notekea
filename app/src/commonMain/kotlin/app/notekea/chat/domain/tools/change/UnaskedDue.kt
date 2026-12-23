package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.core.domain.time.CalendarDate

/**
 * Corrects a task's due day: today, which the person never gave, is dropped, and a past day named without its year
 * moves to the next one; any other day stands.
 */
internal object UnaskedDue {
    /**
     * [steps] with no due [today] on a task when the request names no time ([isTimed]), and a past day one of its
     * [days], as codes, names without its year moved to the next one.
     */
    fun of(
        steps: List<PlannedStep>,
        isTimed: Boolean,
        days: List<String>,
        today: CalendarDate?
    ): List<PlannedStep> {
        if (today == null) return steps

        return steps.map { step ->
            val due = step[ActionField.DUE]?.let { CalendarDate.ofExactIso(it) }

            when {
                step.kind != ActionKind.ADD_TASK || due == null -> step
                isTimed -> step.copy(fields = step.fields + (ActionField.DUE to comingOf(due, days, today).iso))
                due == today -> step.copy(fields = step.fields - ActionField.DUE)
                else -> step
            }
        }
    }

    private fun comingOf(due: CalendarDate, days: List<String>, today: CalendarDate): CalendarDate {
        val isYearless = days.any { code ->
            DayCode.isYearless(code) && DayCode.of(code, today)?.contains(due) == true
        }

        return if (isYearless) YearlessDay.ahead(due, today) else due
    }
}
