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
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.figures.FigureValues

/**
 * An answer, or a text added to a note, giving a figure (two digits or more) that no tool gave and the task does not
 * write, a sum the model did itself or made up (`docs/agent-figures.md`): held back once, to work it out or leave it.
 */
internal object AnswerFigures {
    fun heldOf(call: ToolCall, state: TurnState): String? {
        // A total row of 2950 and 360 was added under columns that sum 7050 and 760 (held-out 2, batch 18u).
        val (what, text) = when (call.name) {
            AnswerTool.NAME -> {
                "the answer" to call.text(name = AnswerTool.TEXT)
            }

            // A question answered beside the changes is an answer.
            ProposeTool.NAME -> {
                "the answer" to call.text(name = ProposeTool.ANSWER)
            }

            ChangeTools.append.name -> {
                "the text added" to call.text(name = ActionField.TEXT.written)
            }

            else -> {
                return null
            }
        }

        val unbacked = unbackedOf(text = text, state = state)

        // A figure written into a note is held twice: held once, the 12B added the same wrong total again (held-out 2,
        // batch 18w). So is an answer when a tool worked a figure out: told 6290, the 12B said 3,000 twice (practice
        // 1, 2026-12-16). With nothing worked out it is held once, then said as the model has it.
        val isWritten = call.name == ChangeTools.append.name
        val worked = workedOutOf(state = state)
        val isTwice = isWritten || worked.isNotEmpty()

        val isHeld = unbacked.isNotEmpty() && (
            state.told.add(element = "$TOLD ${call.name}") ||
                (isTwice && state.told.add(element = "$TOLD ${call.name} again"))
            )

        if (!isHeld) return null

        // A row added under a table read is given its columns' sums, which then back it.
        val sums = TableSums
            .of(
                text = text,
                note = call.text(name = ActionField.NOTE.written),
                found = Found.textsOf(entries = state.found)
            )
            .takeIf { isWritten }
            ?.also { state.found += Found(text = it, origin = FoundOrigin.WORKED) }

        val given = sums?.let { " The app worked out the $it." }.orEmpty()

        val told = worked
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = "; ", prefix = " The tools gave: ", postfix = ".")
            .orEmpty()

        return "(Not done: $what says ${unbacked.joinToString()}, which no tool gave.$given$told " +
            "${putRightOf(state = state)})"
    }

    // Only with the tools the next call may be: organizing and the web have none that works a figure out.
    private fun putRightOf(state: TurnState): String {
        val left = OfferedTools.leftOf(state = state)

        val working = WORKING.filter {
            left[it] != null
        }

        if (working.isEmpty()) return "Give only the figures the lines you read write, or leave it out."

        return "Work each figure out with ${working.joinToString(separator = " or ")} from the lines you read, or " +
            "leave it out."
    }

    private val WORKING = listOf(TallyTool.NAME, CalculateTool.NAME, DaysTool.NAME)

    /**
     * What the tools worked out, in place of a [conclusion] that still gives a figure none of them gave; null when it
     * gives none. Held twice with its 6290 beside, the 12B ended on 5,700, and the answer took it (practice 1).
     */
    fun workedFor(conclusion: String, state: TurnState): String? {
        val worked = workedOutOf(state = state)

        val isMadeUp =
            worked.isNotEmpty() && unbackedOf(text = conclusion, state = state).isNotEmpty()

        if (!isMadeUp) return null

        // A whole expression worked out says it alone: a tally that added what was spent to what was planned went
        // into the answer beside it.
        return worked
            .filter { it.startsWith(prefix = CALCULATED) }
            .ifEmpty { worked }
            .joinToString(separator = "; ")
    }

    /** Whether a tool worked a figure out this turn. */
    fun isWorked(state: TurnState): Boolean = workedOutOf(state = state).isNotEmpty()

    // The figures of [text] that nothing found, nor the task, the memory or today, writes.
    private fun unbackedOf(text: String, state: TurnState): List<String> {
        // Today and what the person's memory says back a figure as a tool's result does: "## 2026-12-14" in a journal.
        val said = state.memory.map { it.text } + state.context.today
        val results = resultsOf(state = state)

        val backed = (results + state.task + said).flatMap { FigureValues.allIn(text = it) } +
            results.flatMap { LineFigures.workedOut(found = it) }

        // What was worked out may be said rounded, and a share as a percentage: 0.6667 as "67 %".
        val worked = workedOutOf(state = state)
            .mapNotNull { FigureValues.allIn(text = it).lastOrNull() }
            .flatMap {
                listOfNotNull(it, (it * PERCENT).takeIf { share -> share <= MOST_SHARE })
            }

        return FigureValues
            .writtenIn(text = text)
            .filter { written ->
                written.count { it.isDigit() } >= MIN_DIGITS
            }
            .filter { written ->
                val value = FigureValues.valueOf(written = written) ?: return@filter false
                val isBacked = backed.any { FigureValues.isSame(one = it, other = value) }
                !isBacked && worked.none { FigureValues.isRounded(value = it, written = written) }
            }
            .distinct()
    }

    // The loop's own notes, in brackets, back none: held, "the text added says 2950, 360" backed the same wrong total
    // called again (held-out 2, batch 18y).
    private fun resultsOf(state: TurnState): List<String> = state
        .found
        .filterNot { it.isBracketed }
        .map { it.text }

    // What calculate and tally worked out this turn, a line each: "(4500 + 300) - 120 = 4680".
    private fun workedOutOf(state: TurnState): List<String> = resultsOf(state = state)
        .map { it.lineSequence().first() }
        .filter { line ->
            val isSum = WORKED.containsMatchIn(input = line)
            isSum && FigureValues.allIn(text = line).isNotEmpty()
        }
        .distinct()
        .takeLast(n = MOST_WORKED)

    // "tally: not worked out, …" gave no figure.
    private const val CALCULATED = "calculate: "
    private val WORKED = Regex(pattern = "^($CALCULATED.* = |tally \\p{L}+ of )")
    private const val MOST_WORKED = 4
    private const val MIN_DIGITS = 2
    private const val PERCENT = 100

    // A share worth saying as a percentage: ten times the whole.
    private const val MOST_SHARE = 1000.0
    private const val TOLD = "answer figures"
}
