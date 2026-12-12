package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A note written from the template the task asks for is made from it, as "New note from template" does: its
 * properties, date and headings, filled by the app. "A meeting note for my call with Marta, use the template" wrote
 * one with no frontmatter and an agenda made up from other notes (suite3 2 and held-out 20, 2026-12-11).
 */
internal object TemplateNote {
    /** [step] made from its template when it writes from one the task asks for; as it is otherwise. */
    fun of(step: PlannedStep, context: ToolContext): PlannedStep {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return step

        val template = step
            .notes
            .distinct()
            .singleOrNull { ChangeChecks.isAskedTemplate(name = it, context = context) }
            ?: return step

        val kept = step.fields.filterKeys {
            it in KEPT
        }

        return PlannedStep(
            kind = ActionKind.CREATE_NOTE,
            fields = kept + (ActionField.TEMPLATE to template)
        )
    }

    private val KEPT = setOf(ActionField.TITLE, ActionField.FOLDER)
}
