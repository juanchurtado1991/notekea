package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.work.AnswerTool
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

        // Today and what the person's memory says back a figure as a tool's result does: "## 2026-12-14" in a journal.
        val said = state.memory.map { it.text } + state.context.today
        // The loop's own notes, in brackets, back none: held, "the text added says 2950, 360" backed the same wrong
        // total called again (held-out 2, batch 18y).
        val results = state.found.filterNot { it.startsWith(prefix = "(") }

        val backed = (results + state.task + said).flatMap { FigureValues.allIn(text = it) } +
            results.flatMap { LineFigures.workedOut(found = it) }

        val unbacked = FigureValues
            .writtenIn(text = text)
            .filter { written ->
                written.count { it.isDigit() } >= MIN_DIGITS
            }
            .filter { written ->
                val value = FigureValues.valueOf(written = written) ?: return@filter false
                backed.none { FigureValues.isSame(one = it, other = value) }
            }
            .distinct()

        // A figure written into a note is held twice: held once, the 12B added the same wrong total again (held-out 2,
        // batch 18w). So is an answer when a tool worked a figure out: told 6290, the 12B said 3,000 twice (practice
        // 1, 2026-12-16). With nothing worked out it is held once, then said as the model has it.
        val isWritten = call.name == ChangeTools.append.name
        val worked = workedOutOf(results = results)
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
                found = state.found
            )
            .takeIf { isWritten }
            ?.also { state.found += it }

        val given = sums?.let { " The app worked out the $it." }.orEmpty()

        val told = worked
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = "; ", prefix = " The tools gave: ", postfix = ".")
            .orEmpty()

        return "(Not done: $what says ${unbacked.joinToString()}, which no tool gave.$given$told Work each figure " +
            "out with tally, calculate or days from the lines you read, or leave it out.)"
    }

    // What calculate and tally worked out this turn, a line each: "(4500 + 300) - 120 = 4680".
    private fun workedOutOf(results: List<String>): List<String> = results
        .map { it.lineSequence().first() }
        .filter { line ->
            val isSum = WORKED.containsMatchIn(input = line)
            isSum && FigureValues.allIn(text = line).isNotEmpty()
        }
        .distinct()
        .takeLast(n = MOST_WORKED)

    // "tally: not worked out, …" gave no figure.
    private val WORKED = Regex(pattern = "^(calculate: .* = |tally \\p{L}+ of )")
    private const val MOST_WORKED = 4
    private const val MIN_DIGITS = 2
    private const val TOLD = "answer figures"
}
