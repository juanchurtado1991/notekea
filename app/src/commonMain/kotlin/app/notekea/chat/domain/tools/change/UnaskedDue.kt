package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.core.domain.time.CalendarDate

/**
 * A task's due day put right by the code: today, which the person never gave (a fresh batch, 2026-12-13), left out; and
 * a day long past named without its year, the next one ("before march 1", said in December, practice 10, 2026-12-15).
 * Any other day came from somewhere and stands.
 */
internal object UnaskedDue {
    /**
     * [steps] with no due day [today] on a task added when the request names no time ([isTimed]), and with a day
     * long past that it names without its year moved to the next one.
     */
    fun of(
        steps: List<PlannedStep>,
        task: String,
        isTimed: Boolean,
        today: CalendarDate?
    ): List<PlannedStep> {
        if (today == null) return steps

        if (isTimed) {
            return steps.map { comingOf(step = it, task = task, today = today) }
        }

        return steps.map { step ->
            val isUnasked = step.kind == ActionKind.ADD_TASK && step[ActionField.DUE] == today.iso
            if (isUnasked) step.copy(fields = step.fields - ActionField.DUE) else step
        }
    }

    // A day a few weeks past may be meant, a task added late; one half a year past is the next year's.
    private fun comingOf(step: PlannedStep, task: String, today: CalendarDate): PlannedStep {
        val due = step[ActionField.DUE]?.let { DatePhrases.of(phrase = it, today = today) }

        val isPast =
            step.kind == ActionKind.ADD_TASK &&
                due != null &&
                today.epochDay - due.epochDay > HALF_YEAR

        val isYearless =
            due?.month in DatePhrases.monthsOf(text = task) && !YEAR.containsMatchIn(input = task)

        val next = due?.plusMonths(months = CalendarDate.MONTHS.toLong())
        val isMoved = isPast && isYearless

        return if (isMoved) {
            step.copy(fields = step.fields + (ActionField.DUE to next?.iso.orEmpty()))
        } else {
            step
        }
    }

    private val YEAR = Regex(pattern = "\\b(19|20)\\d{2}\\b")
    private const val HALF_YEAR = 183
}
