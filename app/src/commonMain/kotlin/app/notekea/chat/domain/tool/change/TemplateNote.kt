package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.app.DatePhrases
import app.notekea.core.notes.domain.RelativePath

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
            step.notes.any {
                it != template && isNamed(note = it, template = template, task = context.task)
            }

        if (isFromOthers) return step

        val kept = step.fields.filterKeys {
            it in KEPT
        }

        return PlannedStep(
            kind = ActionKind.CREATE_NOTE,
            fields = kept + (ActionField.TEMPLATE to template)
        )
    }

    // A note the task names by its name or by a folder it is in: "my Dune notes" names Books/Dune, "the notes in my
    // Books folder" Books/Dune too. A templates folder, or one named as the template is ("Journal/Daily" for the Daily
    // template), names no source: its word is the template's.
    private fun isNamed(note: String, template: String, task: String): Boolean {
        val parts = note.split('/')
        val own = template.substringAfterLast(delimiter = '/')

        val folders = parts.dropLast(n = 1).filterNot {
            val isTemplates = ChangeChecks.isTemplateFolder(folder = RelativePath(it))
            isTemplates || ChangeMisuse.isWritten(value = it, task = own)
        }

        return (folders + parts.last()).any { ChangeMisuse.isWritten(value = it, task = task) }
    }

    /**
     * [step], a note from a template, dated the day the person's words name when it is not today ("my call with
     * Marta tomorrow"): the app reads the day, as the date tool does, and the template's date is filled with it.
     */
    fun dated(step: PlannedStep, context: ToolContext): PlannedStep {
        val isUndated =
            step.kind == ActionKind.CREATE_NOTE &&
                step[ActionField.TEMPLATE] != null &&
                step[ActionField.DUE] == null

        val today = context.today
        if (!isUndated || today == null) return step

        val day = DatePhrases.of(
            phrase = PastedText.wordsOf(request = context.task),
            today = today
        )

        if (day == null || day == today) return step

        return step.copy(fields = step.fields + (ActionField.DUE to day.iso))
    }

    private val KEPT = setOf(ActionField.TITLE, ActionField.FOLDER)
}
