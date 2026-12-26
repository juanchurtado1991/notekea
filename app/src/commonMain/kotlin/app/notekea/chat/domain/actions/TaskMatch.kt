package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * The open task of a note a step's words mean, as [openOf] finds it among all of them: none when it is a done one.
 * Tasks alike that differ ("call": "Call mom", "Call dentist", or in their dates) are [Several], never the first of
 * them; identical lines are the first.
 */
sealed interface TaskMatch {
    data class One(val task: NoteTask) : TaskMatch

    data class Several(val texts: List<String>) : TaskMatch

    data object None : TaskMatch

    companion object {
        private const val DUE = "📅"
        private val DATE = Regex("[📅⏳🛫✅➕]\\s*${CalendarDate.ISO_PATTERN}")
        private val BLOCK_ID = Regex("\\s\\^[\\w-]+\\s*$")
        private val MARKS = InlineMarks.dropped(true)

        fun of(tasks: List<NoteTask>, wanted: String, isShown: Boolean = false): TaskMatch {
            val tier = openOf(tasks, wanted, isShown, { !it.isDone }, ::textOf)
            val texts = tier.map { textOf(it) }.distinct()

            return when {
                tier.isEmpty() -> None
                texts.size > 1 -> Several(texts)
                else -> One(tier.first())
            }
        }

        /** The text of [task] with its date, which the index keeps apart: two of the same words are told by it. */
        fun textOf(task: NoteTask): String {
            val day = task.date?.iso?.takeIf { it !in task.text }
            return listOfNotNull(task.text.trim(), day?.let { "$DUE $it" }).joinToString(" ")
        }

        /** The tasks of [note] as the plan's steps [before] leave them: added, written otherwise or taken out. */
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

        /**
         * Those of [items] that are the very line [line] writes, never one that only holds its words: written so, else
         * the same but for its marks, Markdown and case. A date is part of it.
         */
        fun <T> writtenAs(items: List<T>, line: String, textOf: (T) -> String): List<T> = items
            .filter { textOf(it).trim() == line.trim() }
            .ifEmpty { items.filter { isWritten(textOf(it), line) } }

        /** Whether [one] and [other] are the same text, their dates too, whatever their Markdown and case. */
        fun isWritten(one: String, other: String): Boolean =
            plain(one).isNotEmpty() && plain(one) == plain(other) && datesOf(one) == datesOf(other)

        private fun datesOf(text: String): Set<String> =
            DATE.findAll(text).map { it.value.replace(StringPatterns.WHITESPACE, "") }.toSet()

        /**
         * The open ones of the tasks [items] that [wanted] means: those written so, else the [closest] of all of them.
         * A done one written so leaves none when [wanted] tells its date, as another of its words is of another day.
         */
        fun <T> openOf(
            items: List<T>,
            wanted: String,
            isShown: Boolean,
            isOpen: (T) -> Boolean,
            textOf: (T) -> String
        ): List<T> {
            val written = writtenAs(items, wanted, textOf)
            val open = written.filter(isOpen)
            val isToldByDate = written.isNotEmpty() && DATE.containsMatchIn(wanted)
            if (open.isNotEmpty() || isToldByDate) return open
            return closest(items, wanted, isShown, textOf).filter(isOpen)
        }

        /**
         * The [items] whose text ([textOf]) [wanted] means: those of its words, else those that hold them, else, unless
         * a card [isShown] them, the longest they hold; none when it has no words. Shared with [LineMatch].
         */
        fun <T> closest(
            items: List<T>,
            wanted: String,
            isShown: Boolean,
            textOf: (T) -> String
        ): List<T> {
            val words = plain(wanted)
            if (words.isEmpty()) return emptyList()

            val plains = items
                .map {
                    it to plain(textOf(it))
                }.filter { (_, text) -> text.isNotEmpty() }

            val same = plains.filter { (_, text) -> text == words }

            val holding = plains.filter { (_, text) -> holdsWhole(text, words) }

            // A line saying only some of what a card showed is another ("Pay rent" for "Pay rent and utilities").
            val held = plains.filter { (_, text) ->
                !isShown && holdsWhole(words, text)
            }

            val longest = held.maxOfOrNull { (_, text) -> text.length }

            return same
                .ifEmpty { holding }
                .ifEmpty {
                    held.filter { (_, text) -> text.length == longest }
                }.map { (item, _) -> item }
        }

        /**
         * Whether [text] holds [part] as whole words: a word cut inside ("tea" in "steak", "rent" in "current") is
         * another word, so it never names the line.
         */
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

                start = text.indexOf(
                    part,
                    start + 1
                )
            }

            return false
        }

        /** [text] as its words alone: no Markdown marks, no link targets, no task dates, lower case. */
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
