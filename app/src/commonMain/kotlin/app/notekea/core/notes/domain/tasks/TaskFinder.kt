package app.notekea.core.notes.domain.tasks

import app.notekea.core.common.forEachLineOutsideCode
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.core.common.markdown.MarkdownSyntax

class TaskFinder {
    fun tasks(text: String): List<TaskMarker> {
        val tasks = mutableListOf<TaskMarker>()

        text.forEachLineOutsideCode { start, end ->
            markerIn(text.substring(start, end), start)?.let { tasks += it }
        }

        return tasks
    }

    fun markerIn(line: String, lineStart: Int): TaskMarker? = MarkdownSyntax.TASK_LINE
        .find(line)
        ?.groups
        ?.get(index = 1)
        ?.let { state ->
            TaskMarker(lineStart + state.range.first, state.value.single() != MarkdownSyntax.TASK_OPEN_STATE)
        }

    fun taskAt(text: String, offset: Int): TaskMarker? {
        val lineStart = text.lineStartAt(offset)

        val lineEnd = text.lineEndAt(offset)

        return tasks(text = text).firstOrNull {
            it.stateIndex in lineStart until lineEnd
        }
    }
}
