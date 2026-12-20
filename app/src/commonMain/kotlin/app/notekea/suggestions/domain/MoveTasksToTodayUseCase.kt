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
 * Moves the open tasks a daily note was left with to the end of today's, each with the lines indented under it: added
 * there first, then taken out of the old note; when the old note cannot be written the move is taken back, so a task
 * is never lost or doubled. A task whose line changed since it was found stays. Returns what was written, or null.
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
        val blocks = blocksOf(body = document.body, tasks = left.tasks)
        if (blocks.isEmpty()) return null
        val moved = blocks.flatMap { linesOf(body = document.body, block = it) }
        val added = added(vaultPath = vaultPath, today = today, lines = moved) ?: return null

        val taken = NoteRewrite(
            path = left.path,
            original = original,
            updated = document.copy(body = without(body = document.body, blocks = blocks)).toText()
        )

        val isTaken = applyLinkUpdates.ifUnchanged(vaultPath = vaultPath, rewrite = taken) != null
        if (isTaken) return listOf(added, taken)

        applyLinkUpdates.ifUnchanged(
            vaultPath = vaultPath,
            rewrite = added.reversed()
        )

        return null
    }

    // Each task's block, in order; a task inside an earlier one's block goes with it.
    private fun blocksOf(body: String, tasks: List<NoteTask>): List<TaskBlock> = tasks
        .sortedBy { it.stateIndex }
        .mapNotNull { blockOf(body = body, task = it) }
        .fold(initial = emptyList()) { kept, block ->
            val isInside = kept.any {
                block.range.first in it.range
            }

            if (isInside) kept else kept + block
        }

    // The task's line and the lines indented under it, while the line is still the open task found.
    private fun blockOf(body: String, task: NoteTask): TaskBlock? {
        val start = body.lastIndexOf(
            char = StringPatterns.NEW_LINE_CHAR,
            startIndex = task.stateIndex
        ) + 1

        val end = lineEndOf(body = body, from = task.stateIndex)
        val line = body.substring(startIndex = start, endIndex = end)

        val isSame =
            end == task.endIndex &&
                body[task.stateIndex] == OPEN &&
                task.text in line

        if (!isSame) return null
        val indent = line.length - line.trimStart().length
        var blockEnd = end

        while (blockEnd < body.length) {
            val next = body.substring(
                startIndex = blockEnd + 1,
                endIndex = lineEndOf(body, from = blockEnd + 1)
            )

            val isUnder = next.isNotBlank() && next.length - next.trimStart().length > indent
            if (!isUnder) break
            blockEnd += next.length + 1
        }

        return TaskBlock(
            range = start until blockEnd,
            indent = indent
        )
    }

    private fun lineEndOf(body: String, from: Int): Int =
        body.indexOf(char = StringPatterns.NEW_LINE_CHAR, startIndex = from).takeIf {
            it >= 0
        } ?: body.length

    // The block's lines, as indented as they were under the task, the task at the start of its line.
    private fun linesOf(body: String, block: TaskBlock): List<String> = body
        .substring(range = block.range)
        .lines()
        .map { it.drop(n = block.indent) }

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
            updated = document.copy(body = body).toText()
        )

        return applyLinkUpdates.ifUnchanged(vaultPath = vaultPath, rewrite = rewrite)
    }

    // The body without the blocks, each with its line break.
    private fun without(body: String, blocks: List<TaskBlock>): String = blocks
        .sortedByDescending { it.range.first }
        .fold(initial = body) { text, block ->
            val end = (block.range.last + 2).coerceAtMost(maximumValue = text.length)
            text.removeRange(startIndex = block.range.first, endIndex = end)
        }

    // A task's lines in its note, and how far its own line is indented.
    private data class TaskBlock(
        val range: IntRange,
        val indent: Int
    )

    private companion object {
        const val OPEN = ' '
    }
}
