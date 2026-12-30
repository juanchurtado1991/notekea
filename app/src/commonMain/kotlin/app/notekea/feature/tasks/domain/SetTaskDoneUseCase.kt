package app.notekea.feature.tasks.domain

import app.notekea.core.common.StringPatterns
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.tasks.TaskMarker
import app.notekea.core.notes.domain.text.NoteDocument

/** Changes only the box character; a note whose line moved or that changes meanwhile is left alone and returns null. */
class SetTaskDoneUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    private val finder = TaskFinder()

    suspend operator fun invoke(vaultPath: String, row: TaskRow): NoteRewrite? {
        val original = noteContentStore.read(vaultPath, row.path)
            ?: return null

        val document = NoteDocument.fromText(original)
        val noteBody = document.body

        val taskInNote = finder
            .tasks(text = noteBody)
            .firstOrNull { it.stateIndex == row.task.stateIndex }
            ?: return null

        if (!endsWhereListed(noteBody, taskInNote, row)) return null

        val isAlreadyChanged = taskInNote.isDone != row.task.isDone
        val newState = taskInNote.toggledState.toString()

        val updatedBody = if (isAlreadyChanged) {
            noteBody
        } else {
            noteBody.replaceRange(taskInNote.stateIndex, taskInNote.stateIndex + 1, newState)
        }

        val rewrite = NoteRewrite(
            row.path,
            original,
            document.copy(body = updatedBody).toText()
        )

        return applyLinkUpdates.ifUnchanged(vaultPath, rewrite)
    }

    private fun endsWhereListed(noteBody: String, taskInNote: TaskMarker, row: TaskRow): Boolean {
        val lineBreak = noteBody.indexOf(StringPatterns.NEW_LINE_CHAR, taskInNote.stateIndex)

        val lineEnd = if (lineBreak >= 0) lineBreak else noteBody.length

        return lineEnd == row.task.endIndex
    }
}
