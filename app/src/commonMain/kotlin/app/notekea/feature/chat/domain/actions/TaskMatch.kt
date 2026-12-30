package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.feature.chat.domain.writing.LineEdit

sealed interface TaskMatch {
    data class One(val task: NoteTask) : TaskMatch

    data class Several(val texts: List<String>) : TaskMatch

    data object None : TaskMatch

    companion object {
        private const val DUE = "📅"
        private val DATE = Regex("[📅⏳🛫✅➕]\\s*${CalendarDate.ISO_PATTERN}")
        private val BLOCK_ID = Regex("\\s\\^[\\w-]+\\s*$")
        private val MARKS = InlineMarks.dropped(true)

        fun of(tasks: List<NoteTask>, wanted: String): TaskMatch {
            val tier = openOf(tasks, wanted, { !it.isDone }, ::textOf)
            val texts = tier.map { textOf(it) }.distinct()

            return when {
                tier.isEmpty() -> None
                texts.size > 1 -> Several(texts)
                else -> One(tier.first())
            }
        }

        fun textOf(task: NoteTask): String {
            val day = task.date?.iso?.takeIf { it !in task.text }
            return listOfNotNull(task.text.trim(), day?.let { "$DUE $it" }).joinToString(" ")
        }

        fun tasksOf(
            note: RelativePath,
            notes: Collection<NoteEntry>,
            before: List<ActionStep>
        ): List<NoteTask> {
            val indexed = PlanPaths
                .noteAt(note, before, notes)
                ?.metadata
                ?.tasks
                .orEmpty()

            return PlanPaths.changesOf(note, before).fold(indexed) { tasks, step -> after(step, tasks) }
        }

        private fun after(step: ActionStep, tasks: List<NoteTask>): List<NoteTask> {
            val line = step.line.orEmpty()
            val old = writtenAs(tasks, LineEdit.textOf(line), ::textOf).firstOrNull()

            return when (step.kind) {
                ActionKind.ADD_TASK -> tasks + openTask(step)
                ActionKind.REMOVE_LINE -> tasks - listOfNotNull(old).toSet()
                ActionKind.CHANGE_LINE -> old?.let { changed(tasks, it, step) } ?: tasks
                else -> tasks
            }
        }

        private fun changed(tasks: List<NoteTask>, old: NoteTask, step: ActionStep): List<NoteTask> {
            val new = LineEdit.written(step.line.orEmpty(), step.text.orEmpty())
            val task = old.copy(text = LineEdit.textOf(new), isDone = LineMarks.of(new).isDone, date = null)
            return tasks.map { if (it == old) task else it }
        }

        private fun openTask(step: ActionStep) = NoteTask(
            -1,
            -1,
            step.text.orEmpty(),
            false,
            date = step.due?.let { CalendarDate.ofExactIso(it) }
        )

        fun <T> writtenAs(items: List<T>, line: String, textOf: (T) -> String): List<T> = items
            .filter { textOf(it).trim() == line.trim() }
            .ifEmpty { items.filter { isWritten(textOf(it), line) } }

        fun isWritten(one: String, other: String): Boolean =
            plain(one).isNotEmpty() && plain(one) == plain(other) && datesOf(one) == datesOf(other)

        private fun datesOf(text: String): Set<String> =
            DATE.findAll(text).map { it.value.replace(StringPatterns.WHITESPACE, "") }.toSet()

        fun <T> openOf(
            items: List<T>,
            wanted: String,
            isOpen: (T) -> Boolean,
            textOf: (T) -> String
        ): List<T> {
            val written = writtenAs(items, wanted, textOf)
            val open = written.filter(isOpen)
            val isToldByDate = written.isNotEmpty() && DATE.containsMatchIn(wanted)
            if (open.isNotEmpty() || isToldByDate) return open
            return closest(items, wanted, textOf).filter(isOpen)
        }

        fun <T> closest(
            items: List<T>,
            wanted: String,
            textOf: (T) -> String
        ): List<T> {
            val words = plain(wanted)
            if (words.isEmpty()) return emptyList()

            val plains = items
                .map {
                    it to plain(textOf(it))
                }.filter { (_, text) -> text.isNotEmpty() }

            val same = plains.filter { (_, text) -> text == words }

            return same
                .ifEmpty { plains.filter { (_, text) -> holdsWhole(text, words) } }
                .map { (item, _) -> item }
        }

        private fun holdsWhole(text: String, part: String): Boolean {
            val opensWord = part.first().isLetterOrDigit()
            val closesWord = part.last().isLetterOrDigit()
            var start = text.indexOf(part)

            while (start >= 0) {
                val end = start + part.length

                val isOpen =
                    !opensWord ||
                        start == 0 ||
                        !text[start - 1].isLetterOrDigit()

                val isClosed =
                    !closesWord ||
                        end == text.length ||
                        !text[end].isLetterOrDigit()

                if (isOpen && isClosed) return true

                start = text.indexOf(part, start + 1)
            }

            return false
        }

        fun plain(text: String): String = text
            .replace(regex = DATE, replacement = "")
            .replace(regex = BLOCK_ID, replacement = "")
            .let(MarkdownPatterns::withLinksShown)
            .replace(regex = MARKS, replacement = "")
            .replace(StringPatterns.WHITESPACE, " ")
            .trim()
            .lowercase()
    }
}
