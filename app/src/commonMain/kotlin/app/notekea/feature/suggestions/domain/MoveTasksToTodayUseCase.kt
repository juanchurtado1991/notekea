package app.notekea.feature.suggestions.domain

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.templates.TodayNote
import app.notekea.core.notes.domain.text.NoteDocument

/** Added to today first, then removed; a failed removal rolls back, so tasks are never lost or doubled. */
class MoveTasksToTodayUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase,
    private val todayNote: TodayNote
) {
    suspend operator fun invoke(vaultPath: String, left: Suggestion.TasksLeft): TasksMove {
        val today = todayNote.open(vaultPath) ?: return TasksMove.NoToday
        if (today == left.path) return TasksMove.Unmoved
        val original = noteContentStore.read(vaultPath, left.path) ?: return TasksMove.Unmoved
        val document = NoteDocument.fromText(original)
        val blocks = blocksOf(document.body, left.tasks)
        if (blocks.isEmpty()) return TasksMove.Unmoved
        val moved = blocks.flatMap { linesOf(document.body, it) }
        val added = added(vaultPath, today, moved) ?: return TasksMove.Unmoved

        val taken = NoteRewrite(
            left.path,
            original,
            document.copy(body = without(document.body, blocks)).toText()
        )

        val isTaken = applyLinkUpdates.ifUnchanged(vaultPath = vaultPath, rewrite = taken) != null
        if (isTaken) return TasksMove.Moved(listOf(added, taken))

        applyLinkUpdates.ifUnchanged(vaultPath, added.reversed())

        return TasksMove.Unmoved
    }

    private fun blocksOf(body: String, tasks: List<NoteTask>): List<TaskBlock> = tasks
        .sortedBy { it.stateIndex }
        .mapNotNull { blockOf(body, it) }
        .fold(emptyList()) { kept, block ->
            val isInside = kept.any {
                block.range.first in it.range
            }

            if (isInside) kept else kept + block
        }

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
            val next = body.substring(blockEnd + 1, body.lineEndAt(blockEnd + 1))

            val isUnder = next.isNotBlank() && next.length - next.trimStart().length > indent
            if (!isUnder) break
            blockEnd += next.length + 1
        }

        return TaskBlock(start until blockEnd, indent)
    }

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
        val tasks = lines.joinToString(StringPatterns.NEW_LINE)

        val rewrite = NoteRewrite(
            today,
            original,
            document.withAppended(tasks).toText()
        )

        return applyLinkUpdates.ifUnchanged(vaultPath, rewrite)
    }

    private fun without(body: String, blocks: List<TaskBlock>): String = blocks
        .sortedByDescending { it.range.first }
        .fold(body) { text, block ->
            val end = (block.range.last + 2).coerceAtMost(text.length)
            text.removeRange(block.range.first, end)
        }

    private data class TaskBlock(val range: IntRange, val indent: Int)

    private companion object {
        const val OPEN = ' '
    }
}
