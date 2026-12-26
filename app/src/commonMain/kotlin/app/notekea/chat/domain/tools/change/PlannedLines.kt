package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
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
    private val changes: List<PlannedStep>
) {
    val lines: List<String> = text.lines()

    private val sections = NoteEntries.sectionsOf(lines)

    /** The headings [place] is under when its line is in others too, so a change of it says where; else null. */
    fun sectionOf(place: IndexedValue<String>): String? = sections[place.index].takeIf {
        listOf(written, lines).any { LinePlace.timesIn(it, place.value) > 1 }
    }

    /** What [tool] is told when nothing says which of [places], where the same line is, it changes. */
    fun untold(tool: String, places: List<IndexedValue<String>>): ToolResult {
        val labels = places.map { (at, line) -> FrameEntry(line.trim(), sections[at]).label }
        val isAskable = labels.distinct().size == labels.size

        val next = if (isAskable) {
            "Ask the person which with ask_user, with these as the options."
        } else {
            "Nothing tells them apart but their place: call ${ChangeTools.rewriteNote.name} with the one to change " +
                "when the task says it, else ask_user."
        }

        return ToolResult(
            "$tool: not added. The note writes it ${places.size} times, and the task does not say which:\n" +
                "${labels.joinToString("\n")}\n$next",
            isAsking = true
        )
    }

    /** The change that writes the line of [place] as it is here; null when the note does. */
    fun writerOf(place: IndexedValue<String>): PlannedStep? = changes.lastOrNull { step ->
        val isThere = step[ActionField.SECTION].let { it == null || it == sections[place.index] }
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

    /**
     * The entry of [path] the [frame] settled, not changed yet; else the one it means, settled or picked by the model,
     * as the proposal leaves it, when the call has [said] it.
     */
    fun meantIn(frame: TaskFrame?, path: RelativePath, said: List<String>): FrameEntry? {
        val entry = frame?.entryOf(path) ?: return null
        val now = afterAll(entry) ?: entry
        val isSaid = said.any { LinePlace.isSame(it, entry.line) || LinePlace.isSame(it, now.line) }
        return now.takeIf { isSaid || isToChange(frame, path) }
    }

    /**
     * What [tool] is told when it has [said] another line of the note than the one the [frame] settled, not changed
     * yet; null for one only miscopied.
     */
    fun otherSaid(tool: String, frame: TaskFrame?, path: RelativePath, said: List<String>): ToolResult? {
        val meant = frame?.settledEntryOf(path)?.line
        if (meant == null || !isToChange(frame, path) || said.any { LinePlace.isSame(it, meant) }) return null
        val other = lines.firstOrNull { line -> line.isNotBlank() && said.any { LinePlace.isSame(it, line) } }

        return other?.let {
            ToolResult(
                "$tool: not added. The task means \"$meant\", not \"${it.trim()}\": call $tool with the one it " +
                    "means, or leave it as it is."
            )
        }
    }

    // Whether the [frame] settled an entry of [path] and the proposal does not change it yet.
    private fun isToChange(frame: TaskFrame, path: RelativePath): Boolean =
        frame.settledEntryOf(path)?.let { afterAll(it) == it } == true

    private fun afterAll(entry: FrameEntry): FrameEntry? = changes.fold<PlannedStep, FrameEntry?>(entry) { now, step ->
        now?.let {
            LinePlace.after(
                it,
                step.kind,
                step[ActionField.LINE],
                step[ActionField.TEXT],
                step[ActionField.SECTION]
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
            return PlannedLines(written, text, changes)
        }

        private fun after(step: PlannedStep, text: String): String? {
            val line = step[ActionField.LINE].orEmpty()
            val written = step[ActionField.TEXT].orEmpty()
            val section = step[ActionField.SECTION]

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
