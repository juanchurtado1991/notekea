package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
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
            ?: templateFolderOf(step, context)?.value
            ?: return step

        return step.copy(fields = step.fields + (ActionField.FOLDER to folder))
    }

    private fun templateFolderOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val path = templateOf(step, context) ?: return null
        val tags = context.notes
            .firstOrNull { it.file.path == path }
            ?.metadata
            ?.tags
            .orEmpty()
        if (tags.isEmpty()) return null

        // The notes with every tag of the template, as written, outside the templates' folders and the root.
        val folders = context.notes.mapNotNull { note ->
            val folder = note.file.path.parent ?: return@mapNotNull null
            val isTagged = tags.all { tag -> hasTag(note, tag) }

            val isOwn =
                isTagged &&
                    !folder.isRoot &&
                    !context.isTemplate(folder)

            folder.takeIf { isOwn }
        }

        // The most notes, then the first folder by path, so a tie never depends on the order of the notes.
        val counts = folders.groupingBy { it }.eachCount()

        return counts
            .keys
            .sortedBy { it.value }
            .maxByOrNull { counts.getValue(it) }
    }

    // The template the note is made from: create_note's, or the one note of a templates' folder write_note writes
    // from ("a meeting note for my call with Marta, use the template" goes where the template's notes go).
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

    // The tag as written: a tag nested under it is another one.
    private fun hasTag(note: NoteEntry, tag: String): Boolean = note.allTags.any {
        it.equals(tag, true)
    }

    private val NOTES = setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES, ActionKind.NOTES_FROM_TEXT)
}
