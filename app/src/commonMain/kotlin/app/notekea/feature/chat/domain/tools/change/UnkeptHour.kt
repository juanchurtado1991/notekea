package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.app.DatePhrases
import app.notekea.feature.chat.domain.tools.app.TimeOfDay
import app.notekea.feature.chat.domain.tools.work.Told

internal object UnkeptHour {
    fun heldOf(tool: String, step: PlannedStep, context: ToolContext): String? {
        if (step.kind != ActionKind.ADD_TASK) return null

        val time = context.reading?.timed.orEmpty()
        val dues = listOfNotNull(step[ActionField.DUE])
        val texts = listOfNotNull(step[ActionField.TEXT])
        val isLeftOut = isLeftOut(time, dues, texts, context.phrases, context.today)
        if (!isLeftOut || !context.work.told.add(Told.HOUR_LEFT_OUT)) return null

        return "$tool: not added yet. The task says \"$time\", and a due day keeps no hour: call $tool again with " +
            "the hour written at the end of its text."
    }

    fun toldOf(
        time: String,
        steps: List<ActionStep>,
        phrases: DatePhrases,
        today: CalendarDate?
    ): ActionProblem? {
        val dated = steps.filter { it.kind == ActionKind.ADD_TASK && it.due != null }
        val isLeftOut = isLeftOut(time, dated.mapNotNull { it.due }, dated.map { it.text.orEmpty() }, phrases, today)
        return if (isLeftOut) ActionProblem.HourUnkept(time) else null
    }

    private fun isLeftOut(
        time: String,
        dues: List<String>,
        texts: List<String>,
        phrases: DatePhrases,
        today: CalendarDate?
    ): Boolean {
        val days = dues.mapNotNull { phrases.of(it, today) }
        val written = texts.flatMap { TimeOfDay.allIn(phrases.restOf(it, days, today)) }

        return dues.isNotEmpty() &&
            askedIn(time, days, phrases, today).any { asked -> written.none { asked.isKeptBy(it) } }
    }

    private fun askedIn(
        time: String,
        days: List<CalendarDate>,
        phrases: DatePhrases,
        today: CalendarDate?
    ): List<TimeOfDay> {
        val rest = phrases.restOf(time, days, today)
        val isRead = phrases.of(time, today) != null
        return if (isRead) TimeOfDay.allIn(rest) else TimeOfDay.clocksIn(rest)
    }
}
