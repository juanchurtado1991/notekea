package app.notekea.suggestions.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.templates.TodayNote

/**
 * Moves the open tasks a daily note was left with to the end of today's: added there first, then taken out of the
 * old note, so a failure never loses one. A task whose line changed since it was found stays where it is. Returns
 * what was written, or null when nothing was.
 */
class MoveTasksToTodayUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase,
    private val todayNote: TodayNote
) {
    suspend operator fun invoke(vaultPath: String, left: Suggestion.TasksLeft): List<NoteRewrite>? {
        val today = todayNote.open(vaultPath = vaultPath)?.takeIf { it != left.path } ?: return null
        val original = noteContentStore.read(vaultPath = vaultPath, path = left.path) ?: return null
        val document = NoteDocument.fromText(text = original)
        val lines = left.tasks.mapNotNull { lineOf(body = document.body, task = it) }
        if (lines.isEmpty()) return null
        val written = lines.map { document.body.substring(range = it).trimStart() }
        val added = added(vaultPath = vaultPath, today = today, lines = written) ?: return null

        val taken = NoteRewrite(
            path = left.path,
            original = original,
            updated = document.copy(body = without(body = document.body, lines = lines)).toText(),
            linkCount = 0
        )

        val isTaken = applyLinkUpdates(vaultPath, listOf(taken)).updated.isNotEmpty()
        return if (isTaken) listOf(added, taken) else listOf(added)
    }

    // The task's line, without its line break, while it still holds the open task found.
    private fun lineOf(body: String, task: NoteTask): IntRange? {
        val isOpen = body.getOrNull(index = task.stateIndex) == OPEN

        val start = body.lastIndexOf(
            char = StringPatterns.NEW_LINE_CHAR,
            startIndex = task.stateIndex
        ) + 1

        val end = task.endIndex.coerceAtMost(maximumValue = body.length)

        val isSame =
            isOpen &&
                start < end &&
                task.text in body.substring(startIndex = start, endIndex = end)

        return (start until end).takeIf { isSame }
    }

    private suspend fun added(
        vaultPath: String,
        today: RelativePath,
        lines: List<String>
    ): NoteRewrite? {
        val original = noteContentStore.read(vaultPath = vaultPath, path = today).orEmpty()
        val document = NoteDocument.fromText(text = original)
        val kept = document.body.trimEnd()

        val before = if (kept.isEmpty()) {
            kept
        } else {
            kept + StringPatterns.NEW_LINE + StringPatterns.NEW_LINE
        }

        val tasks = lines.joinToString(separator = StringPatterns.NEW_LINE)
        val body = before + tasks + StringPatterns.NEW_LINE

        val rewrite = NoteRewrite(
            path = today,
            original = original,
            updated = document.copy(body = body).toText(),
            linkCount = 0
        )

        return rewrite.takeIf { applyLinkUpdates(vaultPath, listOf(it)).updated.isNotEmpty() }
    }

    // The body without [lines], each with its line break.
    private fun without(body: String, lines: List<IntRange>): String = lines
        .sortedByDescending { it.first }
        .fold(initial = body) { text, line ->
            val end = (line.last + 2).coerceAtMost(maximumValue = text.length)
            text.removeRange(startIndex = line.first, endIndex = end)
        }

    private companion object {
        const val OPEN = ' '
    }
}
