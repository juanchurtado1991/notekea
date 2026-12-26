package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * The [lines] of a note as the proposal's changes of single lines leave them, so a later change of one starts from
 * what an earlier one writes and none is lost.
 */
internal class PlannedLines private constructor(
    val lines: List<String>,
    private val changes: List<PlannedStep>
) {
    /** The change that writes [line] as it is here; null when the note does. */
    fun writerOf(line: String): PlannedStep? = changes.lastOrNull { step ->
        step.kind == ActionKind.CHANGE_LINE && writtenBy(step).trim() == line.trim()
    }

    /** The change after which no line reads as [said] any more, though the note has one that does. */
    fun changerOf(said: String): PlannedStep? {
        val isThere = lines.any { LineEdit.isAsWritten(said, it) }
        if (isThere) return null
        return changes.lastOrNull { step -> step[ActionField.LINE]?.let { LineEdit.isAsWritten(said, it) } == true }
    }

    /** Whether the proposal marks the task [line] done. */
    fun isTicked(line: String): Boolean = LineEdit.boxOf(line) == DONE_BOX && changes.any { step ->
        step.kind == ActionKind.COMPLETE_TASK &&
            TaskMatch.of(listOf(taskOf(line)), step[ActionField.TEXT].orEmpty(), true) is TaskMatch.One
    }

    companion object {
        private const val DONE_BOX = "x"
        private const val OPEN_BOX = " "
        private val KINDS = setOf(ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE, ActionKind.COMPLETE_TASK)

        fun of(body: String, path: RelativePath, context: ToolContext): PlannedLines {
            val changes = context.work.changes.filter { step ->
                step.kind in KINDS && step[ActionField.NOTE]?.let(context::noteNamed) == path
            }

            val text = changes.fold(body.lines().joinToString("\n")) { left, step -> after(step, left) ?: left }
            return PlannedLines(text.lines(), changes)
        }

        /** [line] with its open task box ticked. */
        fun ticked(line: String): String {
            if (LineEdit.boxOf(line) != OPEN_BOX) return line
            val state = LineMarks.of(line).boxStart + 1
            return line.replaceRange(state, state + 1, MarkdownSyntax.TASK_DONE_STATES.first().toString())
        }

        private fun after(step: PlannedStep, text: String): String? {
            val line = step[ActionField.LINE].orEmpty()
            val written = step[ActionField.TEXT].orEmpty()
            val section = step[ActionField.SECTION]

            return when (step.kind) {
                ActionKind.CHANGE_LINE -> LineEdit.changed(text, line, written, section)
                ActionKind.REMOVE_LINE -> LineEdit.removed(text, line, section)
                else -> tickedIn(text, written)
            }
        }

        private fun tickedIn(text: String, task: String): String? {
            val lines = text.lines()
            val open = lines.withIndex().filter { (_, line) -> LineEdit.boxOf(line) == OPEN_BOX }
            val found =
                TaskMatch.of(open.map { (_, line) -> taskOf(line) }, task, true) as? TaskMatch.One ?: return null
            val at = open.first { (_, line) -> LineEdit.textOf(line) == found.task.text }.index

            return lines.mapIndexed { index, line -> if (index == at) ticked(line) else line }.joinToString("\n")
        }

        private fun writtenBy(step: PlannedStep): String =
            LineEdit.written(step[ActionField.LINE].orEmpty(), step[ActionField.TEXT].orEmpty())

        private fun taskOf(line: String) = NoteTask(-1, -1, LineEdit.textOf(line), false)
    }
}
