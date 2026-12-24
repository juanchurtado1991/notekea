package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath

// "A meeting note for my call with Marta, use the template" is made from the template, not written from it and
// meetings the model picks, with no frontmatter and an agenda made up. "Summarize Dune with the Book template" names
// its source, and is still written from it.

/**
 * A note written from the template the task asks for, and from no named note or given text, is made from that template
 * as "New note from template" does.
 */
internal object TemplateNote {
    /** [step] made from its template when it writes from one the task asks for ([isAsked]); as it is otherwise. */
    fun of(step: PlannedStep, context: ToolContext, isAsked: Boolean): PlannedStep {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return step

        val template = step.notes.distinct().singleOrNull {
            isAsked && ChangeChecks.isTemplate(it, context)
        }
            ?: proposedOf(step, context)
            ?: return step

        val isFromOthers = context.task.given != null ||
            step.notes.any {
                it != template && isNamed(it, template, context)
            }

        if (isFromOthers) return step

        val kept = step.fields.filterKeys {
            it in KEPT
        }

        return PlannedStep(
            ActionKind.CREATE_NOTE,
            kept + (ActionField.TEMPLATE to template)
        )
    }

    // The template the proposal makes this same new note from: written again without it, the note would lose its
    // headings and take other meetings' tasks. Not one of a page read, whose text the template would leave out, nor
    // of the same title in another folder.
    private fun proposedOf(step: PlannedStep, context: ToolContext): String? {
        val isFromPage = context.web.pagesRead.isNotEmpty()
        if (isFromPage) return null

        val place = NotePlace.of(step)

        return context
            .work
            .changes
            .lastOrNull { other ->
                val made = NotePlace.of(other)

                other.kind == ActionKind.CREATE_NOTE &&
                    made.name == place.name &&
                    (place.folder == null || place.folder == made.folder)
            }?.get(field = ActionField.TEMPLATE)
    }

    // A note the task names by its name or by a folder it is in: "my Dune notes" names Books/Dune, "the notes in my
    // Books folder" Books/Dune too. A templates folder, or one named as the template is ("Journal/Daily" for the Daily
    // template), names no source: its word is the template's.
    private fun isNamed(note: String, template: String, context: ToolContext): Boolean {
        val parts = note.split('/')
        val own = template.substringAfterLast('/')

        val isTemplate = context.isTemplate(RelativePath(note))

        val folders = if (isTemplate) {
            emptyList()
        } else {
            parts.dropLast(n = 1).filterNot { ChangeMisuse.isWritten(it, own) }
        }

        return (folders + parts.last()).any {
            ChangeMisuse.isWritten(it, context.task.words)
        }
    }

    /**
     * [changes] with each note from a template dated the one day the date tool read this turn and the request names, when
     * it is not today and no task's due date.
     */
    fun dated(changes: List<PlannedStep>, context: ToolContext): List<PlannedStep> {
        val today = context.today ?: return changes

        val due = changes
            .mapNotNull { step ->
                step[ActionField.DUE]
            }.toSet()

        val day = context
            .work
            .days
            .filter { isDayAsked(it, today, context) }
            .singleOrNull()
            ?.takeIf {
                it != today && it.iso !in due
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

    // A request that could not be read names whatever day the tool read.
    private fun isDayAsked(day: CalendarDate, today: CalendarDate, context: ToolContext): Boolean {
        val reading = context.reading ?: return true
        return reading.days.any { YearlessDay.aheadOf(it, today)?.first == day }
    }

    private val KEPT = setOf(ActionField.TITLE, ActionField.FOLDER)
}
