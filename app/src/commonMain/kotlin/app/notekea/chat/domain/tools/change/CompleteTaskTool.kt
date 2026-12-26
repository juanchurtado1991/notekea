package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.NoteTextCache

/**
 * `complete_task`: the open task is found in the note as the proposal leaves it ([PlannedLines]), the one the frame
 * settled first. One the note writes in several places is ticked where it is said, and refused when nothing says where.
 */
class CompleteTaskTool(
    private val noteTextCache: NoteTextCache,
    private val change: ChangeTool = ChangeTools.completeTask
) : ChatTool by change {
    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val path = context.noteNamed(call.text(ActionField.NOTE.written))
        val entry = context.notes.firstOrNull { it.file.path == path }
        val said = call.text(ActionField.TEXT.written)

        // What is missing or unknown the change itself says.
        if (path == null || entry == null || said.isEmpty()) return change.run(call, context)

        val body = noteTextCache.bodyOf(context.vaultPath, entry).orEmpty()
        val planned = PlannedLines.of(body, path, context)

        // A line that is no open task is not the one to tick, unless the call says it.
        val meant = planned.meantIn(path, listOf(said), context.frame)?.takeIf {
            LineEdit.isOpen(it.line) || LinePlace.isSame(it.line, said)
        }

        val other = meant?.let { planned.otherSaid(name, path, listOf(said), context.frame) }
        if (other != null) return other

        val wanted = meant?.let { LineEdit.textOf(it.line) } ?: said
        val open = LineEdit.openIn(LinePlace.under(planned.lines, wanted, meant?.section), wanted)
        val first = open.firstOrNull()

        // Never another task that reads as the one meant, under other headings.
        if (first == null && meant != null) return ToolResult("$name: not added. \"$wanted\" is no open task now.")

        // None or several that differ are told by the change itself, with the tasks there are.
        if (first == null || open.any { !LinePlace.isSame(it.value, first.value) }) return change.run(call, context)

        val task = LineEdit.textOf(first.value)
        val section = planned.sectionOf(first)
        val isTold = open.size == 1 || context.frame?.isSeveral == true
        if (!isTold || LineEdit.done(planned.text, task, section) == null) return planned.untold(name, open)

        return change.run(
            call.copy(arguments = call.arguments + (ActionField.TEXT.written to task)),
            context,
            section = section
        )
    }
}
