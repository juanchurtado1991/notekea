package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.core.domain.time.CalendarDate

/**
 * Corrects a task's due day as it is added: today, which the person never gave, is dropped, and a past day named
 * without its year moves to the next one; any other day stands.
 */
internal object UnaskedDue {
    /** [step] with the due day the request of [context] gives it. */
    suspend fun of(step: PlannedStep, context: ToolContext): PlannedStep {
        val today = context.today
        val due = step[ActionField.DUE]?.let { CalendarDate.ofExactIso(it) }

        if (step.kind != ActionKind.ADD_TASK || today == null || due == null) return step

        return when {
            isTimed(context, due == today) -> {
                val coming = comingOf(due, context.reading?.days.orEmpty(), today)
                step.copy(fields = step.fields + (ActionField.DUE to coming.iso))
            }
            due == today -> step.copy(fields = step.fields - ActionField.DUE)
            else -> step
        }
    }

    // Whether the request names a time, as it was read once, or the text it gives does, asked only for a task due
    // today. A request or a text that could not be read is taken to name one.
    private suspend fun isTimed(context: ToolContext, isDueToday: Boolean): Boolean {
        val reading = context.reading ?: return true
        if (reading.isTimed) return true

        val given = context.task.given ?: return false
        return isDueToday && context.wordsFor(WordsQuestions.WHEN, given) != ""
    }

    private fun comingOf(due: CalendarDate, days: List<String>, today: CalendarDate): CalendarDate {
        val isYearless = days.any { code ->
            DayCode.isYearless(code) && DayCode.of(code, today)?.contains(due) == true
        }

        return if (isYearless) YearlessDay.ahead(due, today) else due
    }
}
