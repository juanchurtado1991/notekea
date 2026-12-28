package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.chat.domain.tools.work.Told
import app.notekea.core.domain.time.CalendarDate

/**
 * The hour a request gives a task, whose due day keeps none: asked once in the task's text, and told on the card when
 * it is not there.
 */
internal object UnkeptHour {
    private val NUMBER = Regex("\\d+")
    private val CLOCK = Regex("\\b\\d{1,2}:\\d{2}\\b")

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

    // The day itself may be said by its number beside another word for it, "el lunes 8".
    private fun isLeftOut(time: String, dues: List<String>, texts: List<String>, today: CalendarDate?): Boolean {
        val days = dues.mapNotNull { DatePhrases.of(it, today)?.day }
        val written = texts.flatMap { numbersIn(it) }
        return dues.isNotEmpty() && hoursIn(time, today).any { it !in days && it !in written }
    }

    // The numbers beside a day that is read, "mañana a las 9"; where none is, in a language not read here, only what
    // is written as a clock does, as "8 de maio, 9 de maio" are two days.
    private fun hoursIn(time: String, today: CalendarDate?): List<Int> {
        val isRead = DatePhrases.of(time, today) != null
        val said = if (isRead) DatePhrases.unreadOf(time, today) else CLOCK.findAll(time).joinToString(" ") { it.value }
        return numbersIn(said)
    }

    private fun numbersIn(text: String): List<Int> = NUMBER.findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
}
