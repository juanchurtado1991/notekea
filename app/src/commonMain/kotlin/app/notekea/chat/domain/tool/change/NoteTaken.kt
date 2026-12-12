package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.NoteFileName
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.core.notes.domain.NoteEntry

/**
 * A new note titled as a note the vault has, in its folder or in none: the note asked to change, written as new, failed
 * on Do it ("make the café con leche note a proper recipe", "add an item to the meeting with Marta", held-out 16, 20).
 */
internal object NoteTaken {
    private val NEW_NOTES = setOf(ActionKind.WRITE_FROM_NOTES, ActionKind.CREATE_NOTE)
    private const val SEPARATOR = '/'

    fun of(step: PlannedStep, notes: Collection<NoteEntry>): String? {
        if (step.kind !in NEW_NOTES) return null

        val name = NoteFileName.of(title = step[ActionField.TITLE])
        val folder = step[ActionField.FOLDER]?.trim()?.trim(SEPARATOR)?.takeIf { it.isNotEmpty() }

        val taken = notes.firstOrNull { note ->
            val path = note.file.path
            val isNamed = path.nameWithoutExtension.equals(other = name, ignoreCase = true)
            val isPlaced = folder == null || path.parent?.value.orEmpty().equals(other = folder, ignoreCase = true)
            isNamed && isPlaced
        } ?: return null

        return "${taken.file.path.bare()} is a note of the vault already. To change it, call " +
            "${ChangeTools.rewriteNote.name} (its own text written again) or ${ChangeTools.append.name} (text " +
            "added at its end); a new note takes a title of its own."
    }
}
