package app.notekea.tasks.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.tasks.TaskMarker

/**
 * Checks or unchecks a task from the Tasks tab, changing that one character of its note: to the opposite of what
 * [TaskRow] shows, so a second click before the list changes asks for nothing new. A note that no longer has that line
 * where the index saw it, or changes meanwhile, is left alone. Returns what was written, or null.
 */
class SetTaskDoneUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    private val finder = TaskFinder()

    suspend operator fun invoke(vaultPath: String, row: TaskRow): NoteRewrite? {
        val original = noteContentStore.read(vaultPath = vaultPath, path = row.path)
            ?: return null

        val document = NoteDocument.fromText(text = original)
        val noteBody = document.body

        val taskInNote = finder.tasks(text = noteBody)
            .firstOrNull { it.stateIndex == row.task.stateIndex }
            ?: return null

        if (!endsWhereListed(noteBody = noteBody, taskInNote = taskInNote, row = row)) return null

        val isAlreadyChanged = taskInNote.isDone != row.task.isDone
        val newState = taskInNote.toggledState.toString()

        val updatedBody = if (isAlreadyChanged) {
            noteBody
        } else {
            noteBody.replaceRange(taskInNote.stateIndex, taskInNote.stateIndex + 1, newState)
        }

        val rewrite = NoteRewrite(
            path = row.path,
            original = original,
            updated = document.copy(body = updatedBody).toText(),
            linkCount = 0
        )

        return rewrite.takeIf { applyLinkUpdates(vaultPath, listOf(it)).updated.isNotEmpty() }
    }

    /** Whether the task's line still ends where the list saw it end: if not, the line was edited since. */
    private fun endsWhereListed(noteBody: String, taskInNote: TaskMarker, row: TaskRow): Boolean {
        val lineBreak = noteBody.indexOf(
            char = StringPatterns.NEW_LINE_CHAR,
            startIndex = taskInNote.stateIndex
        )

        val lineEnd = if (lineBreak >= 0) lineBreak else noteBody.length

        return lineEnd == row.task.endIndex
    }
}
