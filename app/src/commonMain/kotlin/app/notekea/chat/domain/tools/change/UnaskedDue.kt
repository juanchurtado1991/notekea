package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLines

/**
 * A task's due day as the person asked for it, settled when the task is added, so no reply tells of a day it does not
 * have. One they never gave nor accepted is left out, whatever day it is, unless one line writes both the task and
 * the day: of the request, of what the turn knows ([ToolContext.known]), a task of the vault or of the card that
 * waits. A day over half a year past, named in English or Spanish with its month and no year, moves to the next.
 */
internal class UnaskedDue(
    // The words of the request that name a day; empty when none do.
    private val time: String,
    known: List<String>,
    private val today: CalendarDate?,
    // The tasks of the vault, a line each with its day.
    private val tasks: List<String> = emptyList(),
    private val task: TurnTask? = null
) {
    private val lines = (known + listOfNotNull(task?.own)).flatMap { it.lines() }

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
        ?.takeIf { due -> dayOf(due) != today || lines.any { isDayIn(it, due) } }

    private fun isUnasked(step: PlannedStep): Boolean {
        if (time.isNotEmpty()) return false

        val due = step[ActionField.DUE].orEmpty()
        val text = step[ActionField.TEXT].orEmpty()
        val isAccepted = task?.isAccepted { isDayIn(it, due) } == true
        return !isAccepted && (lines + tasks).none { MemoryLines.says(it, text) && isDayIn(it, due) }
    }

    // By its number too, as a month's name is read in English and Spanish alone: "15. April", "4月15日". Never by a
    // number of another whole date: 2026-10-05 writes no 10th.
    private fun isDayIn(line: String, due: String): Boolean {
        val day = dayOf(due) ?: return false

        return DatePhrases.of(line, today) == day ||
            CalendarDate.ISO_DAY.findAll(line).any { it.value == day.iso } ||
            NUMBER.findAll(line.replace(CalendarDate.ISO_DAY, " ")).any { it.value.toIntOrNull() == day.day }
    }

    // The month and the year are looked for in the words that name the day, not in the rest of the request.
    private fun comingOf(step: PlannedStep): PlannedStep {
        if (today == null) return step

        val due = step[ActionField.DUE]?.let { dayOf(it) } ?: return step
        val coming = YearlessDay.ahead(due, time, today)

        return if (coming == due) step else step.copy(fields = step.fields + (ActionField.DUE to coming.iso))
    }

    private fun dayOf(due: String): CalendarDate? = DatePhrases.of(due, today)

    companion object {
        private val NUMBER = Regex("\\d+")

        /** [step] as [of] leaves it in the turn of [context], where the day left out is kept to be told. */
        suspend fun settled(step: PlannedStep, context: ToolContext): PlannedStep {
            if (!isDated(step)) return step

            val due = inTurn(context)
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

            return UnaskedDue(timeOf(context), context.known + rows, context.today, tasks + waiting, context.task)
        }

        private fun lineOf(words: List<String>, day: CalendarDate?): String =
            (words + listOfNotNull(day?.iso)).joinToString(" ")

        // The request's, as it was read once; when it names none, those of the text its messages give. Messages whose
        // words for it were not theirs are asked apart, and a text that cannot be read stands whole for them.
        private suspend fun timeOf(context: ToolContext): String {
            val reading = context.reading ?: return context.task.request
            val timed = reading.timed
            if (!timed.isNullOrEmpty()) return timed

            val messages = context.task.messages
            val unread = if (timed == null) messages.map { it.words } else emptyList()

            return (unread + messages.mapNotNull { it.given })
                .map { context.wordsFor(WordsQuestions.WHEN, it) ?: it }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        }
    }
}
