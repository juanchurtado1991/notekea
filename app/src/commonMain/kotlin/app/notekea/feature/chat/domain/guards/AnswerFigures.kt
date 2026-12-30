package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.figures.FigureValues
import app.notekea.core.common.markdown.LineMarks
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.answer.SumsChecked
import app.notekea.feature.chat.domain.loop.OfferedTools
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.app.CalculateTool
import app.notekea.feature.chat.domain.tools.app.DaysTool
import app.notekea.feature.chat.domain.tools.app.TallyTool
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.TurnState

internal object AnswerFigures {
    fun heldOf(call: ToolCall, state: TurnState): Hold? {
        val isAdded = call.name == ChangeTools.append.name
        val text = if (isAdded) call.text(ActionField.TEXT.written) else answerOf(call)
        val unbacked = unbackedOf(text, state)

        // Held twice: told only once, a model gives the same wrong total again.
        val isHeld = unbacked.isNotEmpty() &&
            (state.told.add(Told.FIGURES, call.name) || state.told.add(Told.FIGURES_AGAIN, call.name))

        if (!isHeld) return null

        val sums = TableSums.of(
            text = text,
            note = call.text(ActionField.NOTE.written),
            found = state.found
        )

        val given = sums?.let { " The app worked out the $it." }.orEmpty()

        val told = workedOutOf(state)
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = "; ", prefix = " The tools gave: ", postfix = ".")
            .orEmpty()

        val what = if (isAdded) "the text added" else "the answer"

        return Hold(
            "(Not done: $what says ${unbacked.joinToString()}, which no tool gave.$given$told " +
                "${putRightOf(state)})",
            worked = sums
        )
    }

    private fun answerOf(call: ToolCall): String = when (call.name) {
        AnswerTool.NAME -> call.text(AnswerTool.TEXT)
        ProposeTool.NAME -> call.text(ProposeTool.ANSWER)
        else -> ""
    }

    private fun putRightOf(state: TurnState): String {
        val left = OfferedTools.leftOf(state)

        val working = WORKING.filter {
            left[it] != null
        }

        if (working.isEmpty()) return "Give only the figures the lines you read write, or leave it out."

        return "Work each figure out with ${working.joinToString(" or ")} from the lines you read, or " +
            "leave it out."
    }

    private val WORKING = listOf(TallyTool.NAME, CalculateTool.NAME, DaysTool.NAME)

    fun workedFor(conclusion: String, state: TurnState): String? {
        val worked = workedOutOf(state)

        val isMadeUp = worked.isNotEmpty() && unbackedOf(conclusion, state).isNotEmpty()

        if (!isMadeUp) return null

        return worked
            .filter { it in workedOutOf(state, CalculateTool.NAME) }
            .ifEmpty { worked }
            .joinToString("; ")
    }

    fun madeUpIn(answer: String, state: TurnState): List<String> {
        val beside = state.found.filter { it.isResult }.map { it.result.beside }
        val written = (beside + SumsChecked.totalsIn(answer)).flatMap { FigureValues.readingsIn(it) }

        return unbackedOf(answer, state).filterNot { FigureValues.isAmong(it, written) }
    }

    fun isWorked(state: TurnState): Boolean = workedOutOf(state).isNotEmpty()

    // Earlier chat and the loop's own messages back no figure, or a hold would back the same wrong total.
    private fun unbackedOf(text: String, state: TurnState): List<String> {
        val said = state.memory.map { it.text } + state.context.today + state.turn.said
        val results = state.found.filter { it.isResult && !isOfChange(it, state) }

        val backed = (results.map { it.own } + state.task.text + said).flatMap { FigureValues.readingsIn(it) } +
            results.flatMap { LineFigures.workedOut(it) } +
            state.turn.tables.map { it.rows.size.toDouble() } +
            itemsOf(text)

        val worked = workedOutOf(state = state)
            .mapNotNull { FigureValues.allIn(it).lastOrNull() }
            .flatMap {
                listOfNotNull(it, (it * PERCENT).takeIf { share -> share <= MOST_SHARE })
            }

        return FigureValues
            .writtenIn(text = unnumbered(text).replace(ON_THE_HOUR, ""))
            .filter { written ->
                written.count { it.isDigit() } >= MIN_DIGITS
            }.filter { written ->
                val isRead = FigureValues.valueOf(written) != null
                val isBacked = FigureValues.isAmong(written, backed)

                isRead &&
                    !isBacked &&
                    worked.none { FigureValues.isRounded(it, written) }
            }.distinct()
    }

    private fun itemsOf(text: String): List<Double> {
        val marks = text
            .lines()
            .filter { it.isNotBlank() }
            .map(LineMarks::of)

        val lists = marks.fold(listOf(emptyList<LineMarks>())) { read, line ->
            if (line.isListItem) read.dropLast(1) + listOf(read.last() + line) else read + listOf(emptyList())
        }

        return (lists + listOf(lists.flatten()))
            .flatMap { list -> list.groupBy { it.indent }.values }
            .map { it.size.toDouble() }
    }

    // A change's reply holds what the model wrote, so it proves nothing.
    private fun isOfChange(found: Found, state: TurnState): Boolean =
        found.call?.let { state.tools[it.name] }?.effect == ToolEffect.PROPOSES

    // A list number past the line count is a figure: "360. That is all" gives a total.
    private fun unnumbered(text: String): String {
        val lines = text.lines()

        return lines.joinToString("\n") { line ->
            val marks = LineMarks.of(line)
            val number = marks.marker.dropLast(1).toIntOrNull()
            if (number != null && number <= lines.size) marks.text else line
        }
    }

    private fun workedOutOf(state: TurnState, tool: String? = null): List<String> = state
        .found
        .filter { tool == null || it.isOf(tool) }
        .mapNotNull { it.result.worked }
        .distinct()
        .takeLast(MOST_WORKED)

    // Drops the ":00" of "10:00", which a note may write as "10 am".
    private val ON_THE_HOUR = Regex("(?<=\\d):00(?!\\d)")

    private const val MOST_WORKED = 4
    private const val MIN_DIGITS = 2
    private const val PERCENT = 100

    private const val MOST_SHARE = 1000.0
}
