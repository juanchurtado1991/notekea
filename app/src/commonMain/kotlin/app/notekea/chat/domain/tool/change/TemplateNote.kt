package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

// "A meeting note for my call with Marta, use the template" was written from the template and five meetings the model
// picked: no frontmatter, an agenda made up (suite3 2 and held-out 20, 2026-12-11). "Summarize Dune with the Book
// template" names its source, and is still written from it.

/**
 * A note written from the template the task asks for, and from no note the task names nor text it gives, is made from
 * that template, as "New note from template" does: its properties, date and headings, filled by the app.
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

        val isFromOthers = PastedText.of(request = context.task) != null ||
            step.notes.any { it != template && isNamed(note = it, task = context.task) }

        if (isFromOthers) return step

        val kept = step.fields.filterKeys {
            it in KEPT
        }

        return PlannedStep(
            kind = ActionKind.CREATE_NOTE,
            fields = kept + (ActionField.TEMPLATE to template)
        )
    }

    // A note the task names by its name, its folder aside: "my Dune notes" names Books/Dune.
    private fun isNamed(note: String, task: String): Boolean = ChangeMisuse.isWritten(
        value = note.substringAfterLast(delimiter = '/'),
        task = task
    )

    private val KEPT = setOf(ActionField.TITLE, ActionField.FOLDER)
}
