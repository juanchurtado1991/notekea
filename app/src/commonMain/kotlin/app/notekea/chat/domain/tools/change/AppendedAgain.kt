package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.writing.GoneLines
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.markdown.LineMarks

/** Text appended to a note again in a turn: every line of it already in an earlier append to that note. */
internal object AppendedAgain {
    /**
     * What [tool] says instead of adding [step], whose text an earlier append holds; null for any other step. One that
     * takes the place of [earlier] and leaves a line of it out is held once.
     */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        if (step.kind != ActionKind.APPEND_TEXT) return null

        val note = step[ActionField.NOTE]
        val lines = AppendedText.linesOf(step)
        if (lines.isEmpty()) return null

        val left = earlier
            ?.let { AppendedText.linesOf(it) }
            ?.takeIf { it.containsAll(lines) }
            .orEmpty() - lines

        val isShorter = left.isNotEmpty() && context.work.told.add(Told.LINES_LEFT_OUT, note.orEmpty())

        if (isShorter) {
            return "$tool: not added yet, its text is in the proposal already, with more that it leaves out: " +
                "${left.joinToString("; ")}. To take those lines out, call $tool again with it; else go on."
        }

        val holder = context.work.changes.firstOrNull { other ->
            other.kind == ActionKind.APPEND_TEXT &&
                other != earlier &&
                ChangeChecks.isSameNote(other[ActionField.NOTE], note) &&
                AppendedText.holds(other, step)
        } ?: return null

        return "$tool: not added, its text is in the proposal already, in the append to $note: " +
            "\"${holder[ActionField.TEXT].orEmpty().trim()}\". Add the next change the task asks for, or call " +
            "propose."
    }

    /** [step] with the lines it no longer says of [earlier], whose place it takes: the card shows them. */
    fun inPlaceOf(earlier: PlannedStep, step: PlannedStep): PlannedStep {
        if (step.kind != ActionKind.APPEND_TEXT) return step

        val said = AppendedText
            .linesOf(earlier)
            .filterNot { LineMarks.of(it).isSectionHeading }
            .map { LineEdit.textOf(it) }

        val before = earlier.unsaid + said
        val written = step[ActionField.TEXT].orEmpty()
        val body = before.joinToString("\n")
        val left = before - written.lines().map { LineEdit.textOf(it) }.toSet()
        return step.copy(unsaid = if (GoneLines.isReplaced(written, body)) left else GoneLines.of(written, body))
    }
}
