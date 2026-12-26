package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.RelativePath

/**
 * The [lines] of a note as the proposal's changes of single lines leave them, so a later change of one starts from
 * what an earlier one writes and none is lost.
 */
internal class PlannedLines private constructor(
    private val written: List<String>,
    val text: String,
    private val changes: List<PlannedStep>,
    private val path: RelativePath,
    private val context: ToolContext
) {
    val lines: List<String> = text.lines()

    private val sections = NoteEntries.sectionsOf(lines)
    private val frame = context.frame

    // Whether the frame settled an entry of the note and the proposal does not change its line yet.
    private val isToChange = frame?.settledEntryOf(path)?.let { afterAll(it)?.line == it.line } == true

    /** The headings [place] is under when its line is in others too, so a change of it says where; else null. */
    fun sectionOf(place: IndexedValue<String>): String? = sections[place.index].takeIf {
        listOf(written, lines).any { LinePlace.timesIn(it, place.value) > 1 }
    }

    /** What [tool] is told when nothing says which of [places], where the same line is, it changes. */
    fun untold(tool: String, places: List<IndexedValue<String>>): ToolResult {
        val entries = places.map { (at, line) -> FrameEntry(line.trim(), sections[at]) }
        val isAskable = entries.distinct().size == entries.size
        if (isAskable) context.work.offered += entries.associate { it.label to Chosen(path, it) }

        val next = if (isAskable) {
            "Call $tool with the one the task means, its headings with it as written here. When the task does not " +
                "say, ask_user with these as the options."
        } else {
            "Nothing tells them apart but their place: call ${ChangeTools.rewriteNote.name} with the one to change " +
                "when the task says it, else ask_user."
        }

        return ToolResult(
            "$tool: not added. The note writes it ${places.size} times:\n" +
                "${entries.joinToString("\n") { it.label }}\n$next",
            isAsking = true
        )
    }

    /** The change that writes the line of [place] as it is here; null when the note does. */
    fun writerOf(place: IndexedValue<String>): PlannedStep? = changes.lastOrNull { step ->
        val isThere = step.section.let { it == null || it == sections[place.index] }
        step.kind == ActionKind.CHANGE_LINE && isThere && writtenBy(step).trim() == place.value.trim()
    }

    /** The change after which no line reads as [said] any more, though the note has one that does. */
    fun changerOf(said: String): PlannedStep? {
        val isThere = lines.any { LineEdit.isAsWritten(said, it) }
        if (isThere) return null
        return changes.lastOrNull { step -> step[ActionField.LINE]?.let { LineEdit.isAsWritten(said, it) } == true }
    }

    /** Whether the proposal marks the task [line] done. */
    fun isTicked(line: String): Boolean = LineEdit.boxOf(line) == DONE_BOX && changes.any { step ->
        step.kind == ActionKind.COMPLETE_TASK && LinePlace.isSame(line, step[ActionField.TEXT].orEmpty())
    }

    /** The line [said] with its headings, as [untold] tells it; null when it is said without them. */
    fun labelled(said: String): FrameEntry? = lines
        .takeIf { all -> all.none { LinePlace.isSame(it, said) } }
        ?.zip(sections) { line, section -> FrameEntry(line.trim(), section) }
        ?.singleOrNull { LinePlace.isSame(it.label, said) }

    /**
     * The entry the frame settled, not changed yet, unless another line is [said]; else the one said with its headings,
     * [place]; else the one the frame means, settled or picked by the model, as the proposal leaves it, when the call
     * has [said] it.
     */
    fun meantBy(said: List<String>, place: FrameEntry?): FrameEntry? {
        val entry = frame?.entryOf(path)?.takeIf { place == null || isToChange } ?: return place
        val now = afterAll(entry) ?: entry
        val isSaid = said.any { LinePlace.isSame(it, entry.line) || LinePlace.isSame(it, now.line) }
        return now.takeIf { isSaid || (isToChange && otherOf(entry, said) == null) } ?: place
    }

    /**
     * What [tool] is told when it has [said] another line of the note than the one the frame settled, not changed yet;
     * null for one only miscopied, or one the task's words name too ("put the gym's price in the total").
     */
    fun otherSaid(tool: String, said: List<String>): ToolResult? {
        val meant = frame?.settledEntryOf(path)?.takeIf { isToChange } ?: return null
        val other = otherOf(meant, said) ?: return null
        val own = FrameWords.everyOf(meant.line)
        val words = FrameWords.of(context.task.own).filterNot { FrameWords.holds(own, it) }
        if (words.any { FrameWords.holds(FrameWords.everyOf(other), it) }) return null

        return ToolResult(
            "$tool: not added. The task means \"${meant.line}\", not \"${other.trim()}\": call $tool with the one it " +
                "means, or leave it as it is."
        )
    }

    // The line of the note [said] in place of [meant]; null when that one is said, or none is.
    private fun otherOf(meant: FrameEntry, said: List<String>): String? {
        if (said.any { LinePlace.isSame(it, meant.line) }) return null
        return lines.firstOrNull { line -> line.isNotBlank() && said.any { LinePlace.isSame(it, line) } }
    }

    private fun afterAll(entry: FrameEntry): FrameEntry? = changes.fold<PlannedStep, FrameEntry?>(entry) { now, step ->
        now?.let {
            LinePlace.after(
                it,
                step.kind,
                step[ActionField.LINE],
                step[ActionField.TEXT],
                step.section
            )
        }
    }

    companion object {
        private const val DONE_BOX = "x"
        private val KINDS = setOf(ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE, ActionKind.COMPLETE_TASK)

        fun of(body: String, path: RelativePath, context: ToolContext): PlannedLines {
            val changes = context.work.changes.filter { step ->
                step.kind in KINDS && step[ActionField.NOTE]?.let(context::noteNamed) == path
            }

            val written = body.lines()
            val text = changes.fold(written.joinToString("\n")) { left, step -> after(step, left) ?: left }
            return PlannedLines(written, text, changes, path, context)
        }

        private fun after(step: PlannedStep, text: String): String? {
            val line = step[ActionField.LINE].orEmpty()
            val written = step[ActionField.TEXT].orEmpty()
            val section = step.section

            return when (step.kind) {
                ActionKind.CHANGE_LINE -> LineEdit.changed(text, line, written, section)
                ActionKind.REMOVE_LINE -> LineEdit.removed(text, line, section)
                else -> LineEdit.done(text, written, section)
            }
        }

        private fun writtenBy(step: PlannedStep): String =
            LineEdit.written(step[ActionField.LINE].orEmpty(), step[ActionField.TEXT].orEmpty())
    }
}
