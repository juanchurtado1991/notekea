package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.writing.LineEdit
import app.notekea.feature.chat.domain.writing.LinePlace

class CompleteTaskTool(
    private val noteTextCache: NoteTextCache,
    private val change: ChangeTool = ChangeTools.completeTask
) : ChatTool by change {
    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val path = context.noteNamed(call.text(ActionField.NOTE.written))
        val entry = context.notes.firstOrNull { it.file.path == path }
        val said = call.text(ActionField.TEXT.written)

        if (path == null || entry == null || said.isEmpty()) return change.run(call, context)

        val body = noteTextCache.bodyOf(context.vaultPath, entry).orEmpty()
        val planned = PlannedLines.of(body, path, context)

        val place = planned.labelled(said)
        val other = planned.otherSaid(name, listOf(said))
        if (other != null) return other

        val meant = planned.meantBy(listOf(said), place)
        val wanted = LineEdit.textOf(meant?.line ?: said)

        val open = if (meant == null) {
            LineEdit.openIn(planned.lines, wanted, null)
        } else {
            LineEdit.openWrittenIn(planned.lines, wanted, meant.section)
        }

        val first = open.firstOrNull()

        if (first == null && meant != null) return ToolResult("$name: not added. \"$wanted\" is no open task now.")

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
