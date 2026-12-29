package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.chat.domain.tools.app.TimeOfDay
import app.notekea.chat.domain.tools.work.Told
import app.notekea.core.domain.time.CalendarDate

/**
 * The hour a request gives a task, whose due day keeps none: asked once in the task's text, and told on the card when
 * it is not there.
 */
internal object UnkeptHour {
    /** What [tool] is told, once, of a task [step] whose text leaves the request's hour out; null otherwise. */
    fun heldOf(tool: String, step: PlannedStep, context: ToolContext): String? {
        if (step.kind != ActionKind.ADD_TASK) return null

        val time = context.reading?.timed.orEmpty()
        val dues = listOfNotNull(step[ActionField.DUE])
        val texts = listOfNotNull(step[ActionField.TEXT])
        val isLeftOut = isLeftOut(time, dues, texts, context.today)
        if (!isLeftOut || !context.work.told.add(Told.HOUR_LEFT_OUT)) return null

        return "$tool: not added yet. The task says \"$time\", and a due day keeps no hour: call $tool again with " +
            "the hour written at the end of its text."
    }

    /**
     * What is told of the words of the request that say when, [time], asked on [today]: an hour in them that no task of
     * [steps] with a day writes; null when there is none.
     */
    fun toldOf(time: String, steps: List<ActionStep>, today: CalendarDate?): ActionProblem? {
        val dated = steps.filter { it.kind == ActionKind.ADD_TASK && it.due != null }
        val isLeftOut = isLeftOut(time, dated.mapNotNull { it.due }, dated.map { it.text.orEmpty() }, today)
        return if (isLeftOut) ActionProblem.HourUnkept(time) else null
    }

    private fun isLeftOut(time: String, dues: List<String>, texts: List<String>, today: CalendarDate?): Boolean {
        val days = dues.mapNotNull { DatePhrases.of(it, today) }
        val written = texts.flatMap { TimeOfDay.allIn(DatePhrases.restOf(it, today, days)) }

        return dues.isNotEmpty() && askedIn(time, today, days).any { asked -> written.none { asked.isKeptBy(it) } }
    }

    // The numbers beside a day that is read, "mañana a las 9"; where none is, in a language not read here, only what
    // is written as a clock does, as "8 de maio, 9 de maio" are two days.
    private fun askedIn(time: String, today: CalendarDate?, days: List<CalendarDate>): List<TimeOfDay> {
        val rest = DatePhrases.restOf(time, today, days)
        val isRead = DatePhrases.of(time, today) != null
        return if (isRead) TimeOfDay.allIn(rest) else TimeOfDay.clocksIn(rest)
    }
}
