package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.RelativePath

// "A meeting note for my call with Marta, use the template" was written from the template and five meetings the model
// picked: no frontmatter, an agenda made up (suite3 2 and held-out 20, 2026-12-11). "Summarize Dune with the Book
// template" names its source, and is still written from it.

/**
 * A note written from the template the task asks for, and from no note the task names nor text it gives, is made from
 * that template, as "New note from template" does: its properties, date and headings, filled by the app.
 */
internal object TemplateNote {
    /** [step] made from its template when it writes from one the task asks for ([isAsked]); as it is otherwise. */
    fun of(step: PlannedStep, context: ToolContext, isAsked: Boolean): PlannedStep {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return step

        val template = step.notes.distinct().singleOrNull {
            isAsked && ChangeChecks.isTemplate(name = it, context = context)
        }
            ?: proposedOf(step = step, context = context)
            ?: return step

        val isFromOthers = PastedText.of(request = context.task) != null ||
            step.notes.any {
                it != template && isNamed(note = it, template = template, context = context)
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

    // The template the proposal makes this same new note from: written again without it, the fifth time, the note lost
    // its headings and took two other meetings' tasks (suite 2, 2026-12-16). Not one of a page read, whose text the
    // template would leave out, nor of the same title in another folder.
    private fun proposedOf(step: PlannedStep, context: ToolContext): String? {
        val isFromPage = context.web.pagesRead.isNotEmpty()
        if (isFromPage) return null

        val folder = step[ActionField.FOLDER]

        return context
            .work
            .changes
            .lastOrNull { other ->
                val place = other[ActionField.FOLDER]
                val isSameFolder = folder == null || folder.equals(other = place, ignoreCase = true)

                val isSameTitle = other[ActionField.TITLE].equals(
                    other = step[ActionField.TITLE],
                    ignoreCase = true
                )

                other.kind == ActionKind.CREATE_NOTE &&
                    isSameTitle &&
                    isSameFolder
            }
            ?.get(field = ActionField.TEMPLATE)
    }

    // A note the task names by its name or by a folder it is in: "my Dune notes" names Books/Dune, "the notes in my
    // Books folder" Books/Dune too. A templates folder, or one named as the template is ("Journal/Daily" for the Daily
    // template), names no source: its word is the template's.
    private fun isNamed(note: String, template: String, context: ToolContext): Boolean {
        val parts = note.split('/')
        val own = template.substringAfterLast(delimiter = '/')

        val isTemplate = context.isTemplate(path = RelativePath(value = note))

        val folders = if (isTemplate) {
            emptyList()
        } else {
            parts.dropLast(n = 1).filterNot { ChangeMisuse.isWritten(value = it, task = own) }
        }

        return (folders + parts.last()).any {
            ChangeMisuse.isWritten(value = it, task = context.task)
        }
    }

    /**
     * [changes], the proposal at the turn's end, with each note from a template dated the day the date tool read
     * this turn from the person's own words, when that is one day, not today and no task's due date.
     */
    fun dated(changes: List<PlannedStep>, context: ToolContext): List<PlannedStep> {
        val due = changes.mapNotNull { step ->
            step[ActionField.DUE]
        }.toSet()

        val day = context
            .work
            .days
            .filterKeys { ChangeMisuse.isWritten(value = it, task = context.task) }
            .values
            .distinct()
            .singleOrNull()
            ?.takeIf {
                it != context.today && it.iso !in due
            }
            ?: return changes

        return changes.map { step ->
            val isUndated =
                step.kind == ActionKind.CREATE_NOTE &&
                    step[ActionField.TEMPLATE] != null &&
                    step[ActionField.DUE] == null

            if (isUndated) step.copy(fields = step.fields + (ActionField.DUE to day.iso)) else step
        }
    }

    private val KEPT = setOf(ActionField.TITLE, ActionField.FOLDER)
}
