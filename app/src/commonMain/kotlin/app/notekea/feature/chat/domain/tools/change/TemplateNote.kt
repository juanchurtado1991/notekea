package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.app.YearlessDay

// A note from a template is made as is, not written by the model, which loses its frontmatter and invents content.

internal object TemplateNote {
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

        return PlannedStep(ActionKind.CREATE_NOTE, kept + (ActionField.TEMPLATE to template))
    }

    // A note the proposal already makes from the template must keep it, or rewriting loses the template's headings.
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

    fun dated(changes: List<PlannedStep>, context: ToolContext): List<PlannedStep> {
        val today = context.today ?: return changes

        val due = changes
            .mapNotNull { step ->
                step[ActionField.DUE]
            }.toSet()

        val day = context
            .work
            .days
            .filterKeys { ChangeMisuse.isWritten(it, context.task.words) }
            .map { (phrase, day) -> YearlessDay(context.phrases).ahead(day, phrase, today) }
            .distinct()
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

    private val KEPT = setOf(ActionField.TITLE, ActionField.FOLDER)
}
