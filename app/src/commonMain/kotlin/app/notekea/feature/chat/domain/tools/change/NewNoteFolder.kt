package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.NamedFolders
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ToolContext

internal object NewNoteFolder {
    fun placed(step: PlannedStep, context: ToolContext): PlannedStep {
        val isUnplaced = step.kind in ActionKind.NEW_NOTES && step[ActionField.FOLDER] == null
        if (!isUnplaced) return step

        val folder = waitingFolderOf(step, context)
            ?: context.newNotes
            ?: templateFolderOf(step, context)?.value
            ?: return step

        return step.copy(fields = step.fields + (ActionField.FOLDER to folder))
    }

    // The person may have picked it on the card.
    private fun waitingFolderOf(step: PlannedStep, context: ToolContext): String? {
        val name = NotePlace.of(step).name

        return context.waiting
            .firstOrNull { it.kind in ActionKind.ONE_NEW_NOTE && NotePlace.nameOf(it.title.orEmpty()) == name }
            ?.folder
            ?.let { if (it.isRoot) NamedFolders.VAULT else it.value }
    }

    private fun templateFolderOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val path = templateOf(step, context) ?: return null
        val tags = context.notes
            .firstOrNull { it.file.path == path }
            ?.metadata
            ?.tags
            .orEmpty()
        if (tags.isEmpty()) return null

        val folders = context.notes.mapNotNull { note ->
            val folder = note.file.path.parent ?: return@mapNotNull null
            val isTagged = tags.all { tag -> hasTag(note, tag) }

            val isOwn =
                isTagged &&
                    !folder.isRoot &&
                    !context.isTemplate(folder)

            folder.takeIf { isOwn }
        }

        // Ties break by folder path, so the result never depends on note order.
        val counts = folders.groupingBy { it }.eachCount()

        return counts
            .keys
            .sortedBy { it.value }
            .maxByOrNull { counts.getValue(it) }
    }

    private fun templateOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val template = step[ActionField.TEMPLATE]

        if (step.kind == ActionKind.CREATE_NOTE) {
            return template?.let { context.noteNamed(it) }
        }

        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        return step
            .notes
            .mapNotNull { context.noteNamed(it) }
            .distinct()
            .singleOrNull { context.isTemplate(it) }
    }

    private fun hasTag(note: NoteEntry, tag: String): Boolean = note.allTags.any {
        it.equals(tag, true)
    }
}
