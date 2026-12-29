package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.CandidateLines
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.frame.RequestWords
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.TextFolder

/** Which lines of a note a change of the turn is to. */
internal object ChangedLines {
    /** Those of the note [frame] means that [step] changes; of one written again, by its text in [rewrites]. */
    fun of(step: PlannedStep, frame: TaskFrame, rewrites: List<ActionStep>): List<FrameEntry> {
        if (step.kind != ActionKind.REWRITE_NOTE) return overwrittenBy(step, frame)
        val rewrite = rewrites.firstOrNull { it.notes == frame.notes } ?: return emptyList()
        return rewordedBy(rewrite)
    }

    /** Whether [step] writes over what a note says. */
    fun isOver(step: PlannedStep): Boolean = step.kind == ActionKind.REWRITE_NOTE || lineOf(step) != null

    /** The line [step] changes, as it says it; null when it changes none. */
    fun lineOf(step: PlannedStep): String? = when (step.kind) {
        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
        ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
        else -> null
    }

    // The line it writes over, where the note has it, unless it is a heading; and the entry it writes again in a line
    // that is none: "## Week" made "## Week - Thu dentist" is a change of the dentist's too.
    private fun overwrittenBy(step: PlannedStep, frame: TaskFrame): List<FrameEntry> {
        val line = lineOf(step) ?: return emptyList()
        val new = step[ActionField.TEXT].takeIf { step.kind == ActionKind.CHANGE_LINE }.orEmpty()
        val copied = frame.lines?.let { copiedIn(it, line, new) }
        if (LineMarks.of(line).isSectionHeading) return listOfNotNull(copied)

        val places = LinePlace.copied(frame.lines?.everyLine.orEmpty(), line) { it }
        val section = step.section
        val own = places.firstOrNull { section == null || it.section == section }
        return listOfNotNull(own ?: FrameEntry(line, section.orEmpty()), copied)
    }

    /**
     * The one of [lines] that a change of [old], which is none of them, to [new] writes there again: of those that
     * write a word of the thing it adds, the one that writes most of what it adds, or the one chosen; null when none
     * does.
     */
    fun copiedIn(lines: CandidateLines, old: String, new: String): FrameEntry? {
        if (LinePlace.copied(lines.entries, old) { it }.isNotEmpty()) return null
        val had = FrameWords.everyOf(old)
        val added = (RequestWords.longOf(new) + FrameWords.namesSaidIn(new)).filterNot { FrameWords.holds(had, it) }

        val copied = lines.entries.associateWith { line ->
            val own = FrameWords.everyOf(line.line)
            added.filter { FrameWords.holds(own, it) }
        }

        return copied
            .filterValues { it.any(lines::isOfThing) }
            .maxWithOrNull(compareBy({ it.value.size }, { it.key in lines.chosen }))
            ?.key
    }

    // The entries with no line left of exactly their words, in their order: "Luis covers Marta" is not "Marta covers
    // Luis". Each copy is counted. A heading, the order of the lines and the marks (a list made a table) are no
    // entry's; nor is a task's box, which only complete_task ticks (`RewriteKept.boxed`).
    private fun rewordedBy(rewrite: ActionStep): List<FrameEntry> {
        // A rewrite's line is its whole note, as it was.
        val old = rewrite.line.orEmpty()
        val new = rewrite.content.joinToString("\n") { it.text }

        val gone = old.lines().mapNotNullTo(mutableListOf()) { line -> wordsOf(line).takeIf { it.isNotEmpty() } }
        new.lines().forEach { gone.remove(wordsOf(it)) }

        val kept = NoteEntries.of(new).map { it.section to wordsOf(it.line) }
        val (inPlace, displaced) = NoteEntries.of(old).partition { (it.section to wordsOf(it.line)) in kept }

        // Of the copies of a line as many are changed as are gone, each taken once: first one its section writes no
        // more.
        return (displaced + inPlace).filter { gone.remove(wordsOf(it.line)) }
    }

    // In their order, and then the codes and the joined words whole: "9:30" is no "9.30".
    private fun wordsOf(line: String): List<String> {
        val text = LineEdit.textOf(line)
        return TextFolder.words(text) + FrameWords.everyOf(text)
    }
}
