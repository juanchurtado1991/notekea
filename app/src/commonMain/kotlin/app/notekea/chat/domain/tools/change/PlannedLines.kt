package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.TaskMatch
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
    private val entries = NoteEntries.placedIn(lines)

    // The entry the frame settled, where the proposal leaves it; null once its line is changed.
    private val settled = context.frame?.entryOf(path)?.let { entry ->
        afterAll(entry)?.takeIf { it.line == entry.line }?.let { LinePlace.now(lines, it) ?: it }
    }

    /** The headings [place] is under when its line is in others too, so a change of it says where; else null. */
    fun sectionOf(place: IndexedValue<String>): String? = sections[place.index].takeIf {
        listOf(written, lines).any { LinePlace.timesIn(it, place.value) > 1 }
    }

    /** What [tool] is told when nothing says which of [places], where the same line is, it changes. */
    fun untold(tool: String, places: List<IndexedValue<String>>): ToolResult {
        val told = places.map { entries[it.index] }
        val isAskable = told.distinct().size == told.size
        if (isAskable) offer(told.map { it.line })

        val next = if (isAskable) {
            "Call $tool with the one the task means, its headings with it as written here. When the task does not " +
                "say, ask_user with these as the options."
        } else {
            "Nothing tells them apart but their place: call ${ChangeTools.rewriteNote.name} with the one to change " +
                "when the task says it, else ask_user."
        }

        return ToolResult(
            "$tool: not added. The note writes it ${places.size} times:\n" +
                "${told.joinToString("\n") { it.label }}\n$next",
            isAsking = true
        )
    }

    /** What [tool] is told when several [alike] lines, that differ, read as the [said] of its [field]. */
    fun alike(tool: String, field: ActionField, alike: List<String>, said: String): ToolResult {
        offer(alike)
        val isTask = field == ActionField.TEXT
        val what = if (isTask) "open tasks" else "lines"
        val shown = if (isTask) alike.map { "- ${LineEdit.textOf(it)}" } else alike

        val next = if (isTask) {
            ", or ask_user when it does not say."
        } else {
            " as ${field.written}, or ask_user with them as the options when it does not say."
        }

        return ToolResult(
            "$tool: not added. ${alike.size} $what of ${path.bare()} read like \"$said\":\n" +
                "${shown.joinToString("\n")}\nCall $tool with the one the task means$next",
            isAsking = true
        )
    }

    // Keeps what each of [written], lines told to ask which, stands for.
    private fun offer(written: List<String>) {
        context.work.offered += entries.filter { it.line in written }.map { Chosen(path, it) }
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
    fun labelled(said: String): FrameEntry? =
        copiedAs(said).singleOrNull()?.takeUnless { LinePlace.isSame(it.line, said) }

    /**
     * The entry the frame settled, not changed yet, unless another line is [said]; else the one said with its headings,
     * [place]; else the one the frame means as the proposal leaves it, when it is the one said.
     */
    fun meantBy(said: List<String>, place: FrameEntry?): FrameEntry? {
        if (settled != null && otherOf(settled, said) == null) return settled
        val entry = context.frame?.entryOf(path)
        if (place != null || entry == null) return place

        val now = afterAll(entry) ?: entry
        val named = said.flatMap { copiedAs(it) }.map { it.line }
        val isGone = named.isEmpty() && said.any { LinePlace.isSame(it, entry.line) }
        return now.takeIf { isGone || entry.line in named || now.line in named }
    }

    /**
     * What [tool] is told when it has [said] another line of the note than the one the frame settled, not changed yet;
     * null for one only miscopied, or one the newest message names too ("put the gym's price in the total").
     */
    fun otherSaid(tool: String, said: List<String>): ToolResult? {
        val meant = settled ?: return null
        val other = otherOf(meant, said) ?: return null
        val (one, another) = if (meant.line == other.line) meant.label to other.label else meant.line to other.line
        val own = FrameWords.everyOf(one)
        val words = FrameWords.of(context.task.newest.own).filterNot { FrameWords.holds(own, it) }
        if (words.any { FrameWords.holds(FrameWords.everyOf(another), it) }) return null

        return ToolResult(
            "$tool: not added. The task means \"$one\", not \"$another\": call $tool with the one it " +
                "means, or leave it as it is."
        )
    }

    // The line [said] in place of [meant]; null when that one is said, or none is. Words that copy no line are of the
    // one they hold some of, as the tools read them: "Bread" is "- Bread and butter", never the milk chosen before.
    private fun otherOf(meant: FrameEntry, said: List<String>): FrameEntry? = said
        .flatMap { copiedAs(it) }
        .ifEmpty { said.flatMap { heldBy(it, it != said.last()) } }
        .takeIf { meant !in it }
        ?.firstOrNull()

    // The new text ([isNew]) holds words of the line it changes, so only a line that holds all of it is meant by it.
    private fun heldBy(said: String, isNew: Boolean): List<FrameEntry> =
        TaskMatch.closest(entries.filter { it.line.isNotEmpty() }, LineEdit.textOf(said), isNew) {
            LineEdit.textOf(it.line)
        }

    private fun copiedAs(said: String): List<FrameEntry> = LinePlace.copied(entries, said) { it }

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
