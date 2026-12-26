package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.domain.markdown.LineMarks

/** An end made where nothing the person said tells which line of a note is meant: they are asked which. */
internal object UnsettledEnd {
    /**
     * The frame the turn of [state] may not end before the person answers: between the line it changes and those the
     * request does not tell it from, or the lines left open when it changes nothing, or no line where one is meant.
     * Null when one it changes is told: what else it changes goes with that one, on the card.
     */
    fun of(state: TurnState): TaskFrame? {
        val frame = state.frame ?: return null
        val changes = state.turn.work.changes
        val lines = changes.mapNotNull { step -> lineOf(step, frame, state) }
        val doubts = lines.map { frame.doubting(it, state.context.today) }
        val isLeft = changes.isEmpty() || changes.any { isOfNoLine(it, state) }

        return when {
            doubts.isNotEmpty() -> doubts.first().takeIf { null !in doubts }
            else -> frame.takeIf { isLeft && it.openEntries.isNotEmpty() }
        }
    }

    // The line of the note [frame] means that [step] changes, where the note writes it. A heading is no such line.
    private fun lineOf(step: PlannedStep, frame: TaskFrame, state: TurnState): FrameEntry? {
        val note = step[ActionField.NOTE]?.let { state.turn.noteNamed(it) }
        if (note != null && note != frame.meant) return null

        val line = when (step.kind) {
            ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
            ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
            else -> null
        }?.takeUnless { LineMarks.of(it).isSectionHeading } ?: return null

        val written = LinePlace.copied(frame.targets.flatMap { it.asked.written }, line) { it }
        val section = step.section
        return written.firstOrNull { section == null || it.section == section } ?: FrameEntry(line, section.orEmpty())
    }

    // Whether [step] writes the note again, or adds a line where none was asked for: a new phone under the two there
    // are, one of them to change.
    private fun isOfNoLine(step: PlannedStep, state: TurnState): Boolean = when (step.kind) {
        ActionKind.REWRITE_NOTE -> true
        ActionKind.APPEND_TEXT, ActionKind.ADD_TASK -> ADDED.none { it in state.reading?.changes.orEmpty() }
        else -> false
    }

    private val ADDED = setOf(AskedChange.ADD_TEXT, AskedChange.ADD_TASK)
}
