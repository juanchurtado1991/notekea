package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.forEachLineOutsideCode
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * Tasks as Obsidian reads them: a list item, also in quotes and callouts, starting with `[ ]`, `[x]` or `[X]` then a
 * space or the line's end. Lines in fenced code are not tasks.
 */
class TaskFinder {
    fun tasks(text: String): List<TaskMarker> {
        val tasks = mutableListOf<TaskMarker>()

        text.forEachLineOutsideCode { start, end ->
            markerIn(
                text.substring(start, end),
                start
            )?.let { tasks += it }
        }

        return tasks
    }

    /** The task of a [line] outside fenced code starting at [lineStart]; null when it holds none. */
    fun markerIn(line: String, lineStart: Int): TaskMarker? = MarkdownSyntax.TASK_LINE
        .find(line)
        ?.groups
        ?.get(index = 1)
        ?.let { state ->
            TaskMarker(
                lineStart + state.range.first,
                state.value.single() != MarkdownSyntax.TASK_OPEN_STATE
            )
        }

    /** Null when the line holding [offset] is not a task. */
    fun taskAt(text: String, offset: Int): TaskMarker? {
        val lineStart = text.lineStartAt(offset)

        val lineEnd = text.lineEndAt(offset)

        return tasks(text = text).firstOrNull {
            it.stateIndex in lineStart until lineEnd
        }
    }
}
