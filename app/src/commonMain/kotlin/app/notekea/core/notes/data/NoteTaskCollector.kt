package app.notekea.core.notes.data

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.tasks.TaskMarker
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.OutlineFinder

/** Body offsets match `NoteDocument`'s, which writes CRLF as `\n` only when every line has it. */
class NoteTaskCollector {
    private val finder = TaskFinder()
    private val fences = FenceTracker()
    private val outline = OutlineFinder()
    private val stripper = MarkdownLineStripper()
    private var offset = 0
    private var heading: String? = null
    private var returns = 0
    private var hasPlainEnd = false
    private val found = mutableListOf<FoundTask>()

    val tasks: List<NoteTask>
        get() = found.map { if (hasPlainEnd) it.withReturns() else it.task }

    fun read(line: String, lineEnd: String = StringPatterns.NEW_LINE) {
        val before = returns

        when (lineEnd) {
            StringPatterns.WINDOWS_NEW_LINE -> returns++
            StringPatterns.NEW_LINE -> hasPlainEnd = true
        }

        if (!fences.read(line)) {
            if (LineMarks.of(line).isSectionHeading) {
                outline
                    .headings(line)
                    .firstOrNull()
                    ?.let { heading = it.text }
            }

            if (TASK_MARK in line) {
                finder.markerIn(line, offset)?.let {
                    found += FoundTask(taskOf(line, it), before, returns)
                }
            }
        }

        offset += line.length + 1
    }

    private fun taskOf(line: String, marker: TaskMarker): NoteTask {
        val plain = PLUGIN_DATE
            .replace(input = line, replacement = StringPatterns.EMPTY)
            .replace(BLOCK_ID, StringPatterns.EMPTY)

        return NoteTask(
            marker.stateIndex,
            offset + line.length,
            stripper.strip(plain, emptyList()).text.trim(),
            marker.isDone,
            heading,
            dateOf(line)
        )
    }

    private fun dateOf(line: String): CalendarDate? {
        val written = PLUGIN_DATE
            .find(line)
            ?.groupValues
            ?.get(index = 1)
            ?: CalendarDate.ISO_DAY_ALONE.find(plainTextOf(line))?.value

        return written?.let { CalendarDate.ofExactIso(it) }
    }

    private fun plainTextOf(line: String): String = MarkdownPatterns
        .proseOf(line = line)
        .replace(regex = ADDRESS, replacement = StringPatterns.EMPTY)
        .replace(OTHER_PLUGIN_DATE, StringPatterns.EMPTY)

    private class FoundTask(
        val task: NoteTask,
        private val before: Int,
        private val throughEnd: Int
    ) {
        fun withReturns(): NoteTask = task.copy(
            stateIndex = task.stateIndex + before,
            endIndex = task.endIndex + throughEnd
        )
    }

    private companion object {
        const val TASK_MARK = '['
        val ADDRESS = Regex("\\S+://\\S+")
        val BLOCK_ID = Regex("\\s+\\^[\\w-]+\\s*$")
        val OTHER_PLUGIN_DATE = Regex("(?:➕|🛫|⏳|✅|❌)\\uFE0F?\\s*${CalendarDate.ISO_PATTERN}")
        val PLUGIN_DATE = Regex("\\s*📅\\s*(${CalendarDate.ISO_PATTERN})")
    }
}
