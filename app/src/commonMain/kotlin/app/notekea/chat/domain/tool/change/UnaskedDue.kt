package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.app.DatePhrases
import app.notekea.core.domain.time.CalendarDate

/**
 * A task added with a due day the person never gave loses it, by the code: "añade a mi nota 1-1 Ana: Ask Ana about
 * the demo video" was added due today, and again in the note a follow-up named (a fresh batch, 2026-12-13). Only
 * today is the model's filler; another day came from somewhere (a task copied with its date, "on the 15th").
 */
internal object UnaskedDue {
    /** [steps] with no due day [today] on a task added when [task], with what it pastes, names no time. */
    fun of(steps: List<PlannedStep>, task: String, today: CalendarDate?): List<PlannedStep> {
        if (today == null || DatePhrases.isTimeNamed(text = task)) return steps

        return steps.map { step ->
            val isUnasked = step.kind == ActionKind.ADD_TASK && step[ActionField.DUE] == today.iso
            if (isUnasked) step.copy(fields = step.fields - ActionField.DUE) else step
        }
    }
}
