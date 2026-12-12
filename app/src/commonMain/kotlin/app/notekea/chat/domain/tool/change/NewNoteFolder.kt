package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Where a new note goes when the task names no folder: the folder the person set for new notes, else, for a note made
 * from a template (create_note's, or a templates' note write_note writes from), where most notes with all its
 * tags are, as the meeting notes are in Meetings.
 */
internal object NewNoteFolder {
    /** [step] placed, when it creates a note and names no folder; as it is otherwise. */
    fun placed(step: PlannedStep, context: ToolContext): PlannedStep {
        val isUnplaced = step.kind in NOTES && step[ActionField.FOLDER] == null
        if (!isUnplaced) return step

        val folder = context.newNotes
            ?: templateFolderOf(step = step, context = context)?.value
            ?: return step

        return step.copy(fields = step.fields + (ActionField.FOLDER to folder))
    }

    private fun templateFolderOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val path = templateOf(step = step, context = context) ?: return null
        val tags = context.notes.firstOrNull { it.file.path == path }?.metadata?.tags.orEmpty()
        if (tags.isEmpty()) return null

        // The notes with every tag of the template, as written, outside the templates' folders and the root.
        val folders = context.notes.mapNotNull { note ->
            val folder = note.file.path.parent ?: return@mapNotNull null
            val isTagged = tags.all { tag -> hasTag(note = note, tag = tag) }

            val isOwn =
                isTagged &&
                    !folder.isRoot &&
                    !ChangeChecks.isTemplateFolder(folder = folder)

            folder.takeIf { isOwn }
        }

        // The most notes, then the first folder by path, so a tie never depends on the order of the notes.
        val counts = folders.groupingBy { it }.eachCount()

        return counts
            .keys
            .sortedBy { it.value }
            .maxByOrNull { counts.getValue(key = it) }
    }

    // The template the note is made from: create_note's, or the one note of a templates' folder write_note writes
    // from ("a meeting note for my call with Marta, use the template" went to the root, suite3 2 and held-out 20).
    private fun templateOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val template = step[ActionField.TEMPLATE]

        if (step.kind == ActionKind.CREATE_NOTE) {
            return template?.let { context.noteNamed(name = it) }
        }

        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        return step
            .notes
            .mapNotNull { context.noteNamed(name = it) }
            .distinct()
            .singleOrNull { isTemplate(path = it) }
    }

    private fun isTemplate(path: RelativePath): Boolean {
        val folder = path.parent ?: return false
        return ChangeChecks.isTemplateFolder(folder = folder)
    }

    // The tag as written: a tag nested under it is another one.
    private fun hasTag(note: NoteEntry, tag: String): Boolean = note.allTags.any {
        it.equals(other = tag, ignoreCase = true)
    }

    private val NOTES =
        setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES, ActionKind.NOTES_FROM_TEXT)
}
