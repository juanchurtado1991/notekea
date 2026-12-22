package app.notekea.suggestions.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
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
        val today = todayNote.open(vaultPath)?.takeIf { it != left.path } ?: return null
        val original = noteContentStore.read(vaultPath, left.path) ?: return null
        val document = NoteDocument.fromText(original)
        val blocks = blocksOf(document.body, left.tasks)
        if (blocks.isEmpty()) return null
        val moved = blocks.flatMap { linesOf(document.body, it) }
        val added = added(vaultPath, today, moved) ?: return null

        val taken = NoteRewrite(
            left.path,
            original,
            document.copy(body = without(document.body, blocks)).toText()
        )

        val isTaken = applyLinkUpdates.ifUnchanged(vaultPath = vaultPath, rewrite = taken) != null
        if (isTaken) return listOf(added, taken)

        applyLinkUpdates.ifUnchanged(
            vaultPath,
            added.reversed()
        )

        return null
    }

    // Each task's block, in order; a task inside an earlier one's block goes with it.
    private fun blocksOf(body: String, tasks: List<NoteTask>): List<TaskBlock> = tasks
        .sortedBy { it.stateIndex }
        .mapNotNull { blockOf(body, it) }
        .fold(emptyList()) { kept, block ->
            val isInside = kept.any {
                block.range.first in it.range
            }

            if (isInside) kept else kept + block
        }

    // The task's line and the lines indented under it, while the line is still the open task found.
    private fun blockOf(body: String, task: NoteTask): TaskBlock? {
        val start = body.lineStartAt(task.stateIndex)
        val end = body.lineEndAt(task.stateIndex)
        val line = body.substring(start, end)

        val isSame =
            end == task.endIndex &&
                body[task.stateIndex] == OPEN &&
                task.text in line

        if (!isSame) return null
        val indent = line.length - line.trimStart().length
        var blockEnd = end

        while (blockEnd < body.length) {
            val next = body.substring(
                blockEnd + 1,
                body.lineEndAt(blockEnd + 1)
            )

            val isUnder = next.isNotBlank() && next.length - next.trimStart().length > indent
            if (!isUnder) break
            blockEnd += next.length + 1
        }

        return TaskBlock(
            start until blockEnd,
            indent
        )
    }

    // The block's lines, as indented as they were under the task, the task at the start of its line.
    private fun linesOf(body: String, block: TaskBlock): List<String> = body
        .substring(range = block.range)
        .lines()
        .map { it.drop(block.indent) }

    private suspend fun added(
        vaultPath: String,
        today: RelativePath,
        lines: List<String>
    ): NoteRewrite? {
        val original = noteContentStore.read(vaultPath, today).orEmpty()
        val document = NoteDocument.fromText(original)
        val kept = document.body.trimEnd()

        val before = if (kept.isEmpty()) {
            kept
        } else {
            kept + StringPatterns.NEW_LINE + StringPatterns.NEW_LINE
        }

        val tasks = lines.joinToString(StringPatterns.NEW_LINE)
        val body = before + tasks + StringPatterns.NEW_LINE

        val rewrite = NoteRewrite(
            today,
            original,
            document.copy(body = body).toText()
        )

        return applyLinkUpdates.ifUnchanged(vaultPath, rewrite)
    }

    // The body without the blocks, each with its line break.
    private fun without(body: String, blocks: List<TaskBlock>): String = blocks
        .sortedByDescending { it.range.first }
        .fold(body) { text, block ->
            val end = (block.range.last + 2).coerceAtMost(text.length)
            text.removeRange(block.range.first, end)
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
