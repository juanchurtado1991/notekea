package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.loop.OfferedTools
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.app.DaysTool
import app.notekea.chat.domain.tools.app.TallyTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.markdown.LineMarks

/**
 * A figure (two digits or more) that no tool gave and the task does not write, a sum the model did itself or made up:
 * an answer, or a text added to a note, that gives one is held back, to work it out or leave it.
 */
internal object AnswerFigures {
    fun heldOf(call: ToolCall, state: TurnState): Hold? {
        val isAdded = call.name == ChangeTools.append.name
        val text = if (isAdded) call.text(ActionField.TEXT.written) else answerOf(call)
        val unbacked = if (isAdded) unbackedOf(text, state) else unbackedIn(text, state)

        // Held twice, as held once a model gives the same wrong total again.
        val isHeld = unbacked.isNotEmpty() &&
            (state.told.add(Told.FIGURES, call.name) || state.told.add(Told.FIGURES_AGAIN, call.name))

        if (!isHeld) return null

        // A row added under a table read is given its columns' sums, which then back it: a total row said 2950 and 360
        // under columns that sum 7050 and 760.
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

    // A question answered beside the changes is an answer.
    private fun answerOf(call: ToolCall): String = when (call.name) {
        AnswerTool.NAME -> call.text(AnswerTool.TEXT)
        ProposeTool.NAME -> call.text(ProposeTool.ANSWER)
        else -> ""
    }

    // Only with the tools the next call may be: organizing and the web have none that works a figure out.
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

    /**
     * What the tools worked out, in place of a [conclusion] that still gives a figure none of them gave; null when it
     * gives none.
     */
    fun workedFor(conclusion: String, state: TurnState): String? {
        val worked = workedOutOf(state)

        val isMadeUp = worked.isNotEmpty() && isMadeUp(conclusion, state)

        if (!isMadeUp) return null

        // A whole expression worked out says it alone: a tally that added what was spent to what was planned went
        // into the answer beside it.
        return worked
            .filter { it in workedOutOf(state, CalculateTool.NAME) }
            .ifEmpty { worked }
            .joinToString("; ")
    }

    /** Whether [answer] gives a figure nothing backs. */
    fun isMadeUp(answer: String, state: TurnState): Boolean = unbackedIn(answer, state).isNotEmpty()

    /** Whether a tool worked a figure out this turn. */
    fun isWorked(state: TurnState): Boolean = workedOutOf(state).isNotEmpty()

    // An answer may say again what this chat said before; a text for a note may not, as a wrong figure would be kept.
    private fun unbackedIn(answer: String, state: TurnState): List<String> =
        unbackedOf(answer, state, state.context.history.flatMap { listOf(it.question, it.reply) })

    // The figures of [text] that nothing found, nor the task, the memory, today or [before], writes. The loop's own
    // lines back none: a hold saying "the text added says 2950, 360" would back the same wrong total called again. Nor
    // do the lines given of a note not read: they are another note's, and not all of it.
    private fun unbackedOf(
        text: String,
        state: TurnState,
        before: List<String> = emptyList()
    ): List<String> {
        // Today and what the person's memory says back a figure as a tool's result does: "## 2026-12-14" in a journal.
        val said = state.memory.map { it.text } + state.context.today + before
        val results = state.found.filter { it.isResult }

        val backed = (results.map { it.own } + state.task.text + said).flatMap { FigureValues.allIn(it) } +
            results.flatMap { LineFigures.workedOut(it) } +
            state.turn.tables.map { it.rows.size.toDouble() }

        // What was worked out may be said rounded, and a share as a percentage: 0.6667 as "67 %".
        val worked = workedOutOf(state = state)
            .mapNotNull { FigureValues.allIn(it).lastOrNull() }
            .flatMap {
                listOfNotNull(it, (it * PERCENT).takeIf { share -> share <= MOST_SHARE })
            }

        return FigureValues
            .writtenIn(text = unnumbered(text))
            .filter { written ->
                written.count { it.isDigit() } >= MIN_DIGITS
            }.filter { written ->
                val value = FigureValues.valueOf(written) ?: return@filter false
                val isBacked = backed.any { FigureValues.isSame(it, value) }
                !isBacked && worked.none { FigureValues.isRounded(it, written) }
            }.distinct()
    }

    // [text] without the numbers of its lists' items, which are no figures: "12. Dune". One past the lines there are
    // counts none: "360. That is all" gives a total.
    private fun unnumbered(text: String): String {
        val lines = text.lines()

        return lines.joinToString("\n") { line ->
            val marks = LineMarks.of(line)
            val number = marks.marker.dropLast(1).toIntOrNull()
            if (number != null && number <= lines.size) marks.text else line
        }
    }

    // What the tools worked out this turn, a line each: "(4500 + 300) - 120 = 4680"; of [tool] alone when one is given.
    private fun workedOutOf(state: TurnState, tool: String? = null): List<String> = state
        .found
        .filter { tool == null || it.isOf(tool) }
        .mapNotNull { it.result.worked }
        .distinct()
        .takeLast(MOST_WORKED)

    private const val MOST_WORKED = 4
    private const val MIN_DIGITS = 2
    private const val PERCENT = 100

    // A share worth saying as a percentage: ten times the whole.
    private const val MOST_SHARE = 1000.0
}
