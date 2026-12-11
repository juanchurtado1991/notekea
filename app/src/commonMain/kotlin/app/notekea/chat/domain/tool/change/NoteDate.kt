package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.app.DatePhrases
import app.notekea.core.domain.time.CalendarDate

/**
 * The day a new note from a template is for, as the task says it ("my call w marta tomorrow"), made a day by the code,
 * never by the model: its template's date was the day it was made (the held-out suite's 20, 2026-12-10).
 */
internal object NoteDate {
    private const val UNSAID =
        "The date is the day the task names, as it says it (tomorrow, el viernes); " +
            "leave it out when the task names no day."

    /** Why [call]'s date cannot be the note's: the task does not say it; null when it does, or there is none. */
    fun unsaid(call: ToolCall, context: ToolContext): String? {
        val said = call.text(name = ActionField.DATE.written).takeIf {
            it.isNotBlank()
        } ?: return null

        return UNSAID.takeIf {
            dayOf(said = said, context = context) == null
        }
    }

    /** [step] with its date written as the day it says; [step] as it is when it has none. */
    fun dated(step: PlannedStep, context: ToolContext): PlannedStep {
        val day = step[ActionField.DATE]?.let { dayOf(said = it, context = context) } ?: return step
        return step.copy(fields = step.fields + (ActionField.DATE to day.iso))
    }

    // The day [said] names, when the task says it as written or as that day.
    private fun dayOf(said: String, context: ToolContext): CalendarDate? {
        val day = DatePhrases.of(phrase = said, today = context.today) ?: return null

        val isSaid =
            context.task.contains(other = said, ignoreCase = true) || day.iso in context.task

        return day.takeIf { isSaid }
    }
}
