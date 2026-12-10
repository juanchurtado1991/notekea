package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.RelativePath

/**
 * Where a note made from a template goes when the task names no folder: where most notes with the template's tags
 * are, as the meeting notes are in Meetings. None when the template has no tags or no note shares them.
 */
internal object TemplateFolder {
    /** [step] placed in its template's folder, when it creates a note from one and names no folder. */
    fun placed(step: PlannedStep, context: ToolContext): PlannedStep {
        val isPlaced = step.kind == ActionKind.CREATE_NOTE && step[ActionField.FOLDER] == null
        val template = step[ActionField.TEMPLATE]?.takeIf { isPlaced } ?: return step
        val folder = of(template = template, context = context) ?: return step
        return step.copy(fields = step.fields + (ActionField.FOLDER to folder.value))
    }

    private fun of(template: String, context: ToolContext): RelativePath? {
        val path = context.noteNamed(name = template) ?: return null
        val entry = context.notes.firstOrNull { it.file.path == path } ?: return null
        val tags = entry.metadata.tags

        // The notes with the template's tags, outside the templates' folder and the vault's root.
        val folders = context.notes.mapNotNull { note ->
            val folder = note.file.path.parent ?: return@mapNotNull null
            val isTagged = tags.any { note.hasTag(tag = it) }

            val isOwn =
                isTagged &&
                    !folder.isRoot &&
                    folder != path.parent

            folder.takeIf { isOwn }
        }

        return folders
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
    }
}
