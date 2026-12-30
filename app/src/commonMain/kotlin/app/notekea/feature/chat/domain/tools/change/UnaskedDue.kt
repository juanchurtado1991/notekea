package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.app.DatePhrases
import app.notekea.feature.chat.domain.tools.app.YearlessDay
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.writing.NoteProperties

internal class UnaskedDue(
    private val time: String,
    known: List<String>,
    private val tasks: List<String>,
    private val noteTold: NoteTold,
    private val phrases: DatePhrases,
    private val today: CalendarDate?
) {
    private val lines = known.flatMap { it.lines() }

    fun of(step: PlannedStep): PlannedStep = when {
        !isDated(step) -> step
        isUnasked(step) -> step.copy(fields = step.fields - ActionField.DUE)
        else -> comingOf(step)
    }

    fun toldOf(step: PlannedStep): String? = step[ActionField.DUE]
        ?.takeIf { isDated(step) && isUnasked(step) }
        ?.takeIf { due -> dayOf(due) != today || lines.any { isDayIn(it, due, step[ActionField.TEXT].orEmpty()) } }

    private fun isUnasked(step: PlannedStep): Boolean {
        if (time.isNotEmpty() && !isOfNote(step)) return false

        val due = step[ActionField.DUE].orEmpty()
        val text = step[ActionField.TEXT].orEmpty()
        return (lines + tasks).none { MemoryLines.says(it, text) && isDayIn(it, due, text) }
    }

    private fun isOfNote(step: PlannedStep): Boolean {
        val due = step[ActionField.DUE].orEmpty()
        val text = step[ActionField.TEXT].orEmpty()
        return due in noteTold.notes && isDayIn(noteTold.answer, due, text) && !isDayIn(noteTold.rest, due, text)
    }

    // Days match by number too, since a name is read in the language of the turn and in English only, but never inside another date.
    private fun isDayIn(line: String, due: String, text: String): Boolean {
        val day = dayOf(due) ?: return false
        val isCounted = day.day in numbersOf(text)

        return isDaySaid(line, day) || (!isCounted && day.day in numbersOf(line))
    }

    private fun numbersOf(line: String): List<Int> = NUMBER
        .findAll(line.replace(CalendarDate.ISO_DAY, " "))
        .mapNotNull { it.value.toIntOrNull() }
        .toList()

    private fun isDaySaid(words: String, day: CalendarDate): Boolean {
        val said = dayOf(words)
        val coming = if (said != null && today != null) YearlessDay(phrases).ahead(said, words, today) else said

        return coming == day || CalendarDate.ISO_DAY.findAll(words).any { it.value == day.iso }
    }

    private suspend fun isAccepted(step: PlannedStep, context: ToolContext): Boolean {
        val day = dayOf(step[ActionField.DUE].orEmpty())?.takeUnless { isOfNote(step) } ?: return false
        return AcceptedAnswer.isOf(context) { isDaySaid(it, day) }
    }

    private fun comingOf(step: PlannedStep): PlannedStep {
        if (today == null) return step

        val due = step[ActionField.DUE]?.let { dayOf(it) } ?: return step
        val coming = YearlessDay(phrases).ahead(due, time, today)

        return if (coming == due) step else step.copy(fields = step.fields + (ActionField.DUE to coming.iso))
    }

    private fun dayOf(due: String): CalendarDate? = phrases.of(due, today)

    class NoteTold(val notes: String, val answer: String, val rest: String)

    companion object {
        private val NUMBER = Regex("\\d+")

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

            val waiting = context.waiting
                .filter { it.kind == ActionKind.ADD_TASK }
                .map { "${it.text.orEmpty()} ${it.due.orEmpty()}" }

            val known = context.known + context.task.own + rows
            return UnaskedDue(
                timeOf(context),
                known,
                tasks + waiting,
                noteToldIn(context),
                context.phrases,
                context.today
            )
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
