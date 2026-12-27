package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.domain.markdown.LineMarks

/** Which lines of a note a change of the turn is to. */
internal object ChangedLines {
    /** Those of the note [frame] means that [step] changes; a note written again is known by its text as [written]. */
    fun of(step: PlannedStep, frame: TaskFrame, written: List<ActionStep>): List<FrameEntry> {
        if (step.kind != ActionKind.REWRITE_NOTE) return overwrittenBy(step, frame)
        val rewrite = written.firstOrNull { it.kind == step.kind && it.notes == frame.notes } ?: return emptyList()
        return rewordedBy(rewrite)
    }

    /** The line [step] changes, as it says it; null when it changes none. */
    fun saidIn(step: PlannedStep): String? = when (step.kind) {
        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
        ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
        else -> null
    }

    // The line it writes over, where the note has it, unless it is a heading; and the entry it writes again in a line
    // that is none: "## Week" made "## Week - Thu dentist" is a change of the dentist's too.
    private fun overwrittenBy(step: PlannedStep, frame: TaskFrame): List<FrameEntry> {
        val line = saidIn(step) ?: return emptyList()
        val new = step[ActionField.TEXT].takeIf { step.kind == ActionKind.CHANGE_LINE }.orEmpty()
        val copied = frame.targets.firstNotNullOfOrNull { it.asked.copiedIn(line, new) }
        if (LineMarks.of(line).isSectionHeading) return listOfNotNull(copied)

        val places = LinePlace.copied(frame.targets.flatMap { it.asked.written }, line) { it }
        val section = step.section
        val own = places.firstOrNull { section == null || it.section == section }
        return listOfNotNull(own ?: FrameEntry(line, section.orEmpty()), copied)
    }

    // The entries with no line left of exactly their words, each copy counted. Of the copies of one, the first gone is
    // that of a section with none left. A heading, the order and the marks (a list made a table) are no entry's.
    private fun rewordedBy(rewrite: ActionStep): List<FrameEntry> {
        val old = rewrite.line.orEmpty()
        val new = rewrite.content.joinToString("\n") { it.text }

        val gone = old.lines().mapNotNullTo(mutableListOf()) { line -> wordsOf(line).takeIf { it.isNotEmpty() } }
        new.lines().forEach { gone.remove(wordsOf(it)) }

        val kept = NoteEntries.of(new).map { it.section to wordsOf(it.line) }

        return NoteEntries
            .of(old)
            .sortedBy { (it.section to wordsOf(it.line)) in kept }
            .filter { gone.remove(wordsOf(it.line)) }
    }

    private fun wordsOf(line: String): Set<String> = FrameWords.everyOf(LineEdit.textOf(line))
}
