package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLines

/**
 * A task's due day as the person asked for it. One they never gave is dropped, whatever day it is, unless a line the
 * turn read writes both the task and the day; a past day named without its year moves to the next one.
 */
internal class UnaskedDue(
    // The words of the request that name a day; empty when none do.
    private val time: String,
    read: List<String>,
    private val today: CalendarDate?
) {
    private val lines = read.flatMap { it.lines() }

    /** [steps] with each task's due day dropped or put right. */
    fun of(steps: List<PlannedStep>): List<PlannedStep> = steps.map { step ->
        if (isUnasked(step)) step.copy(fields = step.fields - ActionField.DUE) else comingOf(step)
    }

    /**
     * The days [of] drops from [steps] that the person is told of. Today, which the chat knows by itself, is one only
     * when something read writes it.
     */
    fun leftOut(steps: List<PlannedStep>): List<String> = steps
        .filter { isUnasked(it) }
        .mapNotNull { it[ActionField.DUE] }
        .filter { due -> dayOf(due) != today || lines.any { isDayIn(it, due) } }
        .distinct()

    private fun isUnasked(step: PlannedStep): Boolean {
        val due = step[ActionField.DUE]
        if (step.kind != ActionKind.ADD_TASK || due == null || time.isNotEmpty()) return false

        val task = step[ActionField.TEXT].orEmpty()
        return lines.none { MemoryLines.says(it, task) && isDayIn(it, due) }
    }

    // By its number too, as a month's name is read in English and Spanish alone: "15. April", "4月15日".
    private fun isDayIn(line: String, due: String): Boolean {
        val day = dayOf(due) ?: return false

        return DatePhrases.of(line, today) == day ||
            NUMBER.findAll(input = line).any { it.value.toIntOrNull() == day.day }
    }

    // The month and the year are looked for in the words that name the day, not in the rest of the request.
    private fun comingOf(step: PlannedStep): PlannedStep {
        if (step.kind != ActionKind.ADD_TASK || today == null) return step

        val due = step[ActionField.DUE]?.let { dayOf(it) } ?: return step
        val coming = YearlessDay.ahead(due, time, today)

        return if (coming == due) step else step.copy(fields = step.fields + (ActionField.DUE to coming.iso))
    }

    private fun dayOf(due: String): CalendarDate? = DatePhrases.of(due, today)

    companion object {
        private val NUMBER = Regex("\\d+")

        /** The due days of [turn], whose request names a day in the words [time]. */
        fun inTurn(turn: ToolContext, time: String): UnaskedDue {
            val rows = turn.tables.flatMap { it.rows }.map { row ->
                (listOf(row.note.nameWithoutExtension) + row.cells + listOfNotNull(row.date?.iso)).joinToString(" ")
            }

            return UnaskedDue(time, turn.known + rows, turn.today)
        }
    }
}
