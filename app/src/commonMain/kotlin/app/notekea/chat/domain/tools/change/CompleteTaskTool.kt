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

        val place = planned.labelled(said)
        val other = planned.otherSaid(name, listOf(said))
        if (other != null) return other

        val meant = planned.meantBy(listOf(said), place)
        val wanted = LineEdit.textOf(meant?.line ?: said)

        // The one meant is that line alone; only what the model says of none is read by its words.
        val open = if (meant == null) {
            LineEdit.openIn(planned.lines, wanted, null)
        } else {
            LineEdit.openWrittenIn(planned.lines, wanted, meant.section)
        }

        val first = open.firstOrNull()

        // Never another task that reads as the one meant, under other headings.
        if (first == null && meant != null) return ToolResult("$name: not added. \"$wanted\" is no open task now.")

        // None is told by the change itself, with the tasks there are.
        if (first == null) return change.run(call, context)

        val isSeveral = open.any { !LinePlace.isSame(it.value, first.value) }
        if (isSeveral) return planned.alike(name, ActionField.TEXT, open.map { it.value.trim() }.distinct(), said)
        if (open.size > 1 && context.frame?.isEvery != true) return planned.untold(name, open)

        return change.run(
            call.copy(arguments = call.arguments + (ActionField.TEXT.written to LineEdit.textOf(first.value))),
            context,
            StepPlace(planned.sectionOf(first))
        )
    }
}
