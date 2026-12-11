package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A template the task asks for, given as something no note is named: the 12B at 3 bits passed the template's text,
 * left out as unnamed, and the meeting note was made empty at the root (held-out case 20).
 */
internal object TemplateNamed {
    /** Why [step] is not added, checked before the unnamed are dropped: a template that names no note. */
    fun unknown(step: PlannedStep, context: ToolContext): String? {
        val template = step[ActionField.TEMPLATE] ?: return null
        val isCreated = step.kind == ActionKind.CREATE_NOTE
        val isAsked = isCreated && ChangeChecks.isTemplateAsked(task = context.task)
        if (!isAsked || context.noteNamed(name = template) != null) return null

        val templates = context.notes.map { it.file.path }.filter { path ->
            path.parent?.let { ChangeChecks.isTemplateFolder(folder = it) } == true
        }

        val names = templates.joinToString { "\"${it.bare()}\"" }
        val known = if (templates.isEmpty()) "" else " The vault's templates: $names."

        return "A template is given by the name of its note, never its text.$known Call create_note again " +
            "with the template's name."
    }
}
