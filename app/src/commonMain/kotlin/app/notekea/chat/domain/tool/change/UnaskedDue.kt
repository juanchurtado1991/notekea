package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.app.DatePhrases

/**
 * A task added with a due day the person never gave loses it, by the code: "añade a mi nota 1-1 Ana: Ask Ana about
 * the demo video" was added due today, and again in the note a follow-up named (a new batch written with no
 * context, 2026-12-13). A day, a period or a date the person's words name keeps it.
 */
internal object UnaskedDue {
    /** [steps] with no due day on a task added when [task], the person's request, names no time. */
    fun of(steps: List<PlannedStep>, task: String): List<PlannedStep> {
        if (DatePhrases.isTimeNamed(text = PastedText.wordsOf(request = task))) return steps

        return steps.map { step ->
            val isUnasked = step.kind == ActionKind.ADD_TASK && step[ActionField.DUE] != null
            if (isUnasked) step.copy(fields = step.fields - ActionField.DUE) else step
        }
    }
}
