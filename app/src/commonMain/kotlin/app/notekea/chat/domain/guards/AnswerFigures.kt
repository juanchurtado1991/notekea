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
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.SourceMarks
import app.notekea.core.domain.figures.FigureValues

/**
 * An answer, or a text added to a note, giving a figure (two digits or more) that no tool gave and the task does not
 * write, a sum the model did itself or made up: held back once, to work it out or leave it.
 */
internal object AnswerFigures {
    fun heldOf(call: ToolCall, state: TurnState): Hold? {
        // A total row must match what its columns sum: never 2950 and 360 under columns that sum 7050 and 760.
        val (what, text) = when (call.name) {
            AnswerTool.NAME -> {
                "the answer" to call.text(AnswerTool.TEXT)
            }

            // A question answered beside the changes is an answer.
            ProposeTool.NAME -> {
                "the answer" to call.text(ProposeTool.ANSWER)
            }

            ChangeTools.append.name -> {
                "the text added" to call.text(ActionField.TEXT.written)
            }

            else -> {
                return null
            }
        }

        val unbacked = unbackedOf(text, state)

        // A figure written into a note is held twice, as held once a model adds the same wrong total again. So is an
        // answer when a tool worked a figure out. With nothing worked out it is held once, then said as the model has
        // it.
        val isWritten = call.name == ChangeTools.append.name
        val worked = workedOutOf(state)
        val isTwice = isWritten || worked.isNotEmpty()

        val isHeld = unbacked.isNotEmpty() && (
            state.told.add(Told.FIGURES, call.name) ||
                (isTwice && state.told.add(Told.FIGURES_AGAIN, call.name))
        )

        if (!isHeld) return null

        // A row added under a table read is given its columns' sums, which then back it.
        val sums = TableSums
            .of(
                text = text,
                note = call.text(ActionField.NOTE.written),
                found = state.found
            ).takeIf { isWritten }

        val given = sums?.let { " The app worked out the $it." }.orEmpty()

        val told = worked
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = "; ", prefix = " The tools gave: ", postfix = ".")
            .orEmpty()

        return Hold(
            "(Not done: $what says ${unbacked.joinToString()}, which no tool gave.$given$told ${putRightOf(state)})",
            worked = sums
        )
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
     * gives none, as a conclusion held twice may still end on a figure of its own.
     */
    fun workedFor(conclusion: String, state: TurnState): String? {
        val worked = workedOutOf(state)

        val isMadeUp = worked.isNotEmpty() && unbackedOf(conclusion, state).isNotEmpty()

        if (!isMadeUp) return null

        // A whole expression worked out says it alone: a tally that added what was spent to what was planned went
        // into the answer beside it.
        return worked
            .filter { it in workedOutOf(state, CalculateTool.NAME) }
            .ifEmpty { worked }
            .joinToString("; ")
    }

    /** Whether a tool worked a figure out this turn. */
    fun isWorked(state: TurnState): Boolean = workedOutOf(state).isNotEmpty()

    // The figures of [text] that nothing found, nor the task, the memory or today, writes. The loop's own lines back
    // none: a hold saying "the text added says 2950, 360" would back the same wrong total called again.
    private fun unbackedOf(text: String, state: TurnState): List<String> {
        // Today and what the person's memory says back a figure as a tool's result does: "## 2026-12-14" in a journal.
        val said = state.memory.map { it.text } + state.context.today
        val results = state.found.filter { it.isResult }

        val backed = (Found.textsOf(results) + state.task.text + said).flatMap { FigureValues.allIn(it) } +
            results.flatMap { LineFigures.workedOut(it) }

        // What was worked out may be said rounded, and a share as a percentage: 0.6667 as "67 %".
        val worked = workedOutOf(state = state)
            .mapNotNull { FigureValues.allIn(it).lastOrNull() }
            .flatMap {
                listOfNotNull(it, (it * PERCENT).takeIf { share -> share <= MOST_SHARE })
            }

        // A page's mark is its number, no figure.
        return FigureValues
            .writtenIn(SourceMarks.without(text))
            .filter { written ->
                written.count { it.isDigit() } >= MIN_DIGITS
            }.filter { written ->
                val value = FigureValues.valueOf(written) ?: return@filter false
                val isBacked = backed.any { FigureValues.isSame(it, value) }
                !isBacked && worked.none { FigureValues.isRounded(it, written) }
            }.distinct()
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
