package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.frame.NoteEntries
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.writing.LineEdit
import app.notekea.feature.chat.domain.writing.LinePlace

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

    private val settled = context.frame?.entryOf(path)?.let { entry ->
        afterAll(entry)?.takeIf { it.line == entry.line }?.let { LinePlace.now(lines, it) ?: it }
    }

    fun sectionOf(place: IndexedValue<String>): String? = sections[place.index].takeIf {
        listOf(written, lines).any { LinePlace.timesIn(it, place.value) > 1 }
    }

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
                "${told.joinToString("\n") { it.label }}\n$next"
        )
    }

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
                "${shown.joinToString("\n")}\nCall $tool with the one the task means$next"
        )
    }

    private fun offer(written: List<String>) {
        context.work.offered += entries.filter { it.line in written }.map { Chosen(path, it) }
    }

    fun writerOf(place: IndexedValue<String>): PlannedStep? = changes.lastOrNull { step ->
        val isThere = step.section.let { it == null || it == sections[place.index] }
        step.kind == ActionKind.CHANGE_LINE && isThere && writtenBy(step).trim() == place.value.trim()
    }

    fun changerOf(said: String): PlannedStep? {
        val isThere = lines.any { LineEdit.isAsWritten(said, it) }
        if (isThere) return null
        return changes.lastOrNull { step -> step[ActionField.LINE]?.let { LineEdit.isAsWritten(said, it) } == true }
    }

    fun isTicked(line: String): Boolean = LineEdit.boxOf(line) == DONE_BOX && changes.any { step ->
        step.kind == ActionKind.COMPLETE_TASK && LinePlace.isSame(line, step[ActionField.TEXT].orEmpty())
    }

    fun labelled(said: String): FrameEntry? =
        copiedAs(said).singleOrNull()?.takeUnless { LinePlace.isSame(it.line, said) }

    fun meantBy(said: List<String>, place: FrameEntry?): FrameEntry? {
        if (settled != null && otherOf(settled, said) == null) return settled
        val entry = context.frame?.entryOf(path)
        if (place != null || entry == null) return place

        val now = afterAll(entry) ?: entry
        val named = said.flatMap { copiedAs(it) }.map { it.line }
        val isGone = named.isEmpty() && said.any { LinePlace.isSame(it, entry.line) }
        return now.takeIf { isGone || entry.line in named || now.line in named }
    }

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

    // Words that copy no line stand for the line that holds some of them, as the tools read them.
    private fun otherOf(meant: FrameEntry, said: List<String>): FrameEntry? = said
        .flatMap { copiedAs(it) }
        .ifEmpty { said.flatMap { heldBy(it) } }
        .takeIf { meant !in it }
        ?.firstOrNull()

    private fun heldBy(said: String): List<FrameEntry> =
        TaskMatch.closest(entries.filter { it.line.isNotEmpty() }, LineEdit.textOf(said)) {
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
