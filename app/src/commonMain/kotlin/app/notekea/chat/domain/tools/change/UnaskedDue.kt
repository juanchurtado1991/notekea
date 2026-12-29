package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLines

/**
 * A task's due day as the person asked for it, settled when the task is added, so no reply tells of a day it does not
 * have. One they never gave nor accepted is left out, whatever day it is, unless one line writes both the task and
 * the day: of the request, of what the turn knows ([ToolContext.known]), a task of the vault or of the card that
 * waits. Nor did they give the day they told a note by when asked which: "the one of the 23rd" is that note's. A day
 * over half a year past, named in English or Spanish with its month and no year, moves to the next.
 */
internal class UnaskedDue(
    // The words of the request that name a day; empty when none do.
    private val time: String,
    known: List<String>,
    private val today: CalendarDate?,
    // The tasks of the vault, a line each with its day.
    private val tasks: List<String> = emptyList(),
    private val noteTold: NoteTold? = null
) {
    private val lines = known.flatMap { it.lines() }

    /** [step] with its due day left out or put right, when it is a task with one. */
    fun of(step: PlannedStep): PlannedStep = when {
        !isDated(step) -> step
        isUnasked(step) -> step.copy(fields = step.fields - ActionField.DUE)
        else -> comingOf(step)
    }

    /**
     * The day [of] leaves out of [step], when the person is told of it. Today, which the chat knows by itself, is told
     * only when something known writes it.
     */
    fun toldOf(step: PlannedStep): String? = step[ActionField.DUE]
        ?.takeIf { isDated(step) && isUnasked(step) }
        ?.takeIf { due -> dayOf(due) != today || lines.any { isDayIn(it, due, step[ActionField.TEXT].orEmpty()) } }

    private fun isUnasked(step: PlannedStep): Boolean {
        if (time.isNotEmpty() && !isOfNote(step)) return false

        val due = step[ActionField.DUE].orEmpty()
        val text = step[ActionField.TEXT].orEmpty()
        return (lines + tasks).none { MemoryLines.says(it, text) && isDayIn(it, due, text) }
    }

    // Whether the day of [step] is the one the person answered which note by, and nothing else they wrote names it.
    private fun isOfNote(step: PlannedStep): Boolean {
        val due = step[ActionField.DUE].orEmpty()
        val text = step[ActionField.TEXT].orEmpty()
        val told = noteTold?.takeIf { due in it.notes } ?: return false
        return isDayIn(told.answer, due, text) && !isDayIn(told.rest, due, text)
    }

    // By its number too, as a month's name is read in English and Spanish alone: "15. April", "4月15日". Never by a
    // number of another whole date, 2026-10-05 writes no 10th, nor by one of the task's own [text]: "buy 10 eggs".
    private fun isDayIn(line: String, due: String, text: String): Boolean {
        val day = dayOf(due) ?: return false
        val isCounted = day.day in numbersOf(text)

        return isDaySaid(line, day) || (!isCounted && day.day in numbersOf(line))
    }

    private fun numbersOf(line: String): List<Int> = NUMBER
        .findAll(line.replace(CalendarDate.ISO_DAY, " "))
        .mapNotNull { it.value.toIntOrNull() }
        .toList()

    // Whether [words] name [day] as a day, never by a number alone: "Sprint 15" is no 15th.
    private fun isDaySaid(words: String, day: CalendarDate): Boolean {
        val said = dayOf(words)
        val coming = if (said != null && today != null) YearlessDay.ahead(said, words, today) else said

        return coming == day || CalendarDate.ISO_DAY.findAll(words).any { it.value == day.iso }
    }

    // Whether the person, asked back, accepted the day of [step].
    private suspend fun isAccepted(step: PlannedStep, context: ToolContext): Boolean {
        val day = dayOf(step[ActionField.DUE].orEmpty())?.takeUnless { isOfNote(step) } ?: return false
        return AcceptedAnswer.isOf(context) { isDaySaid(it, day) }
    }

    // The month and the year are looked for in the words that name the day, not in the rest of the request.
    private fun comingOf(step: PlannedStep): PlannedStep {
        if (today == null) return step

        val due = step[ActionField.DUE]?.let { dayOf(it) } ?: return step
        val coming = YearlessDay.ahead(due, time, today)

        return if (coming == due) step else step.copy(fields = step.fields + (ActionField.DUE to coming.iso))
    }

    private fun dayOf(due: String): CalendarDate? = DatePhrases.of(due, today)

    /** What the person typed when asked which of [notes], whose names and properties are given; and the [rest]. */
    class NoteTold(val notes: String, val answer: String, val rest: String)

    companion object {
        private val NUMBER = Regex("\\d+")

        /** [step] as [of] leaves it in the turn of [context], where the day left out is kept to be told. */
        suspend fun settled(step: PlannedStep, context: ToolContext): PlannedStep {
            if (!isDated(step)) return step

            val due = inTurn(context)
            if (due.isUnasked(step) && due.isAccepted(step, context)) return step

            val settled = due.of(step)
            due.toldOf(step)?.let { context.work.leaveOut(it, settled) }
            return settled
        }

        private fun isDated(step: PlannedStep): Boolean =
            step.kind == ActionKind.ADD_TASK && step[ActionField.DUE] != null

        private suspend fun inTurn(context: ToolContext): UnaskedDue {
            val rows = context.tables.flatMap { it.rows }.map { row ->
                lineOf(listOf(row.note.nameWithoutExtension) + row.cells, row.date)
            }

            val tasks = context.notes.flatMap { it.metadata.tasks }.map { lineOf(listOf(it.text), it.date) }

            // A day on the card that waits was proved when it was put there.
            val waiting = context.waiting
                .filter { it.kind == ActionKind.ADD_TASK }
                .map { "${it.text.orEmpty()} ${it.due.orEmpty()}" }

            val known = context.known + context.task.own + rows
            return UnaskedDue(timeOf(context), known, context.today, tasks + waiting, noteToldIn(context))
        }

        private fun noteToldIn(context: ToolContext): NoteTold {
            val task = context.task
            val typed = task.after.filterIsInstance<TaskPart.Answered>().filter { it.isTyped }
            val offered = typed.flatMap { it.offered }.map { it.note }
            val notes = context.notes.filter { it.file.path in offered }

            return NoteTold(
                notes.joinToString("\n") { it.file.path.bare() + "\n" + NoteProperties.linesOf(it) },
                typed.joinToString("\n") { it.answer },
                task.copy(after = task.after - typed.toSet()).own
            )
        }

        private fun lineOf(words: List<String>, day: CalendarDate?): String =
            (words + listOfNotNull(day?.iso)).joinToString(" ")

        // The request's, as it was read once; when it names none, those of the text its messages give. Messages whose
        // words for it were not theirs are asked apart, and a text whose reply cannot be read stands whole for them.
        // Words not theirs twice name no day.
        private suspend fun timeOf(context: ToolContext): String {
            val reading = context.reading ?: return context.task.request
            val timed = reading.timed
            if (!timed.isNullOrEmpty()) return timed

            val messages = context.task.messages
            val unread = if (timed == null) messages.map { it.words } else emptyList()

            return (unread + messages.mapNotNull { it.given })
                .map { context.fieldsFor(WordsQuestions.WHEN, it)?.let { read -> read.values.first().orEmpty() } ?: it }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        }
    }
}
